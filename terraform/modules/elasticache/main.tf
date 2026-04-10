# ─────────────────────────────────────────────────────────────────────────────
# Auth Token (stored in Secrets Manager)
# ─────────────────────────────────────────────────────────────────────────────
resource "random_password" "auth_token" {
  length           = 32
  special          = false # Redis auth tokens must not contain certain special chars
}

resource "aws_secretsmanager_secret" "redis_auth" {
  name                    = "${var.cluster_id}/redis/auth-token"
  recovery_window_in_days = 0

  tags = var.tags
}

resource "aws_secretsmanager_secret_version" "redis_auth" {
  secret_id     = aws_secretsmanager_secret.redis_auth.id
  secret_string = jsonencode({ auth_token = random_password.auth_token.result })
}

# ─────────────────────────────────────────────────────────────────────────────
# Cache Subnet Group
# ─────────────────────────────────────────────────────────────────────────────
resource "aws_elasticache_subnet_group" "this" {
  name        = "${var.cluster_id}-subnet-group"
  description = "Subnet group for ${var.cluster_id} Redis cluster"
  subnet_ids  = var.subnet_ids

  tags = merge(var.tags, { Name = "${var.cluster_id}-subnet-group" })
}

# ─────────────────────────────────────────────────────────────────────────────
# Security Group
# ─────────────────────────────────────────────────────────────────────────────
resource "aws_security_group" "redis" {
  name        = "${var.cluster_id}-redis-sg"
  description = "Security group for ${var.cluster_id} ElastiCache Redis"
  vpc_id      = var.vpc_id

  ingress {
    description     = "Redis from EKS nodes and allowed SGs"
    from_port       = var.port
    to_port         = var.port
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

  tags = merge(var.tags, { Name = "${var.cluster_id}-redis-sg" })

  lifecycle {
    create_before_destroy = true
  }
}

# ─────────────────────────────────────────────────────────────────────────────
# Parameter Group
# ─────────────────────────────────────────────────────────────────────────────
resource "aws_elasticache_parameter_group" "this" {
  name        = "${var.cluster_id}-redis7"
  family      = "redis7"
  description = "Parameter group for ${var.cluster_id} Redis 7.x"

  parameter {
    name  = "maxmemory-policy"
    value = "allkeys-lru"
  }

  parameter {
    name  = "notify-keyspace-events"
    value = "" # disable keyspace notifications by default
  }

  tags = merge(var.tags, { Name = "${var.cluster_id}-redis7" })

  lifecycle {
    create_before_destroy = true
  }
}

# ─────────────────────────────────────────────────────────────────────────────
# Replication Group (supports both cluster-mode-disabled and cluster-mode-enabled)
# ─────────────────────────────────────────────────────────────────────────────
resource "aws_elasticache_replication_group" "this" {
  replication_group_id = var.cluster_id
  description          = var.description

  engine         = "redis"
  engine_version = var.engine_version
  node_type      = var.node_type
  port           = var.port

  # Sharding
  num_node_groups         = var.num_node_groups
  replicas_per_node_group = var.replicas_per_node_group

  # HA
  automatic_failover_enabled = var.automatic_failover
  multi_az_enabled           = var.multi_az_enabled

  # Network
  subnet_group_name  = aws_elasticache_subnet_group.this.name
  security_group_ids = [aws_security_group.redis.id]

  # Security
  at_rest_encryption_enabled = var.at_rest_encryption_enabled
  transit_encryption_enabled = var.transit_encryption_enabled
  auth_token                 = random_password.auth_token.result

  # Maintenance & snapshots
  snapshot_retention_limit = var.snapshot_retention_limit
  snapshot_window          = var.snapshot_window
  maintenance_window       = var.maintenance_window

  parameter_group_name = aws_elasticache_parameter_group.this.name

  apply_immediately = true

  tags = merge(var.tags, { Name = var.cluster_id })

  lifecycle {
    ignore_changes = [auth_token] # rotation handled outside Terraform
  }
}
