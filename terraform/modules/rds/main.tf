# ─────────────────────────────────────────────────────────────────────────────
# Random master password — stored in AWS Secrets Manager automatically by RDS
# ─────────────────────────────────────────────────────────────────────────────
resource "random_password" "master" {
  length           = 24
  special          = true
  override_special = "!#$%&*()-_=+[]{}<>:?"
}

resource "aws_secretsmanager_secret" "rds_master" {
  name                    = "${var.identifier}/rds/master-password"
  recovery_window_in_days = 0 # allow immediate deletion in dev/test

  tags = var.tags
}

resource "aws_secretsmanager_secret_version" "rds_master" {
  secret_id = aws_secretsmanager_secret.rds_master.id
  secret_string = jsonencode({
    username = var.master_username
    password = random_password.master.result
    engine   = "postgres"
    port     = var.db_port
    dbname   = "postgres"
  })
}

# ─────────────────────────────────────────────────────────────────────────────
# DB Subnet Group
# ─────────────────────────────────────────────────────────────────────────────
resource "aws_db_subnet_group" "this" {
  name        = "${var.identifier}-subnet-group"
  description = "Subnet group for ${var.identifier} RDS instance"
  subnet_ids  = var.subnet_ids

  tags = merge(var.tags, { Name = "${var.identifier}-subnet-group" })
}

# ─────────────────────────────────────────────────────────────────────────────
# Security Group
# ─────────────────────────────────────────────────────────────────────────────
resource "aws_security_group" "rds" {
  name        = "${var.identifier}-rds-sg"
  description = "Security group for ${var.identifier} RDS PostgreSQL"
  vpc_id      = var.vpc_id

  ingress {
    description     = "PostgreSQL from EKS nodes and allowed SGs"
    from_port       = var.db_port
    to_port         = var.db_port
    protocol        = "tcp"
    security_groups = var.security_group_ids
  }

  egress {
    description = "Allow all outbound"
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = merge(var.tags, { Name = "${var.identifier}-rds-sg" })

  lifecycle {
    create_before_destroy = true
  }
}

# ─────────────────────────────────────────────────────────────────────────────
# Parameter Group — tuned for PostgreSQL 16
# ─────────────────────────────────────────────────────────────────────────────
resource "aws_db_parameter_group" "this" {
  name        = "${var.identifier}-pg16"
  family      = "postgres16"
  description = "Custom parameter group for ${var.identifier}"

  parameter {
    name  = "shared_preload_libraries"
    value = "pg_stat_statements"
  }

  parameter {
    name  = "log_min_duration_statement"
    value = "1000" # log queries slower than 1 s
  }

  parameter {
    name  = "log_connections"
    value = "1"
  }

  tags = merge(var.tags, { Name = "${var.identifier}-pg16" })

  lifecycle {
    create_before_destroy = true
  }
}

# ─────────────────────────────────────────────────────────────────────────────
# RDS Instance
# ─────────────────────────────────────────────────────────────────────────────
resource "aws_db_instance" "this" {
  identifier = var.identifier

  # Engine
  engine         = "postgres"
  engine_version = var.engine_version

  # Size
  instance_class        = var.instance_class
  allocated_storage     = var.allocated_storage
  max_allocated_storage = var.max_allocated_storage
  storage_type          = "gp3"
  storage_encrypted     = true

  # Access
  db_name  = "postgres"
  username = var.master_username
  password = random_password.master.result
  port     = var.db_port

  # Network
  db_subnet_group_name   = aws_db_subnet_group.this.name
  vpc_security_group_ids = [aws_security_group.rds.id]
  publicly_accessible    = false

  # HA & backups
  multi_az                  = var.multi_az
  backup_retention_period   = var.backup_retention_days
  backup_window             = "03:00-04:00"
  maintenance_window        = "Mon:04:00-Mon:05:00"
  auto_minor_version_upgrade = true

  # Params
  parameter_group_name = aws_db_parameter_group.this.name

  # Lifecycle
  deletion_protection       = var.deletion_protection
  skip_final_snapshot       = var.skip_final_snapshot
  final_snapshot_identifier = var.skip_final_snapshot ? null : "${var.identifier}-final-snapshot"
  apply_immediately         = var.apply_immediately

  # Monitoring
  monitoring_interval             = 60
  monitoring_role_arn             = aws_iam_role.rds_monitoring.arn
  performance_insights_enabled    = true
  performance_insights_retention_period = 7
  enabled_cloudwatch_logs_exports = ["postgresql", "upgrade"]

  tags = merge(var.tags, { Name = var.identifier })

  depends_on = [aws_secretsmanager_secret_version.rds_master]
}

# ─────────────────────────────────────────────────────────────────────────────
# Enhanced Monitoring IAM Role
# ─────────────────────────────────────────────────────────────────────────────
data "aws_iam_policy_document" "rds_monitoring_assume" {
  statement {
    actions = ["sts:AssumeRole"]
    principals {
      type        = "Service"
      identifiers = ["monitoring.rds.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "rds_monitoring" {
  name               = "${var.identifier}-rds-monitoring"
  assume_role_policy = data.aws_iam_policy_document.rds_monitoring_assume.json
  tags               = var.tags
}

resource "aws_iam_role_policy_attachment" "rds_monitoring" {
  role       = aws_iam_role.rds_monitoring.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonRDSEnhancedMonitoringRole"
}

# ─────────────────────────────────────────────────────────────────────────────
# Application Databases
# Create each database listed in var.databases using a null_resource + psql.
# This runs once after the instance is available. In production pipelines you
# would typically use a migration tool (Flyway / Liquibase) instead.
# ─────────────────────────────────────────────────────────────────────────────
resource "null_resource" "create_databases" {
  for_each = toset(var.databases)

  triggers = {
    db_instance_id = aws_db_instance.this.id
    db_name        = each.key
  }

  provisioner "local-exec" {
    command = <<-EOT
      PGPASSWORD="${random_password.master.result}" \
      psql \
        --host="${aws_db_instance.this.address}" \
        --port="${var.db_port}" \
        --username="${var.master_username}" \
        --dbname="postgres" \
        --command="SELECT 'CREATE DATABASE ${each.key}' WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = '${each.key}')\\gexec"
    EOT
  }

  depends_on = [aws_db_instance.this]
}
