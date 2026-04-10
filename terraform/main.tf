# ─────────────────────────────────────────────────────────────────────────────
# VPC
# ─────────────────────────────────────────────────────────────────────────────
module "vpc" {
  source  = "terraform-aws-modules/vpc/aws"
  version = "~> 5.0"

  name = "${var.project_name}-${var.environment}-vpc"
  cidr = var.vpc_cidr

  azs             = var.availability_zones
  private_subnets = var.private_subnet_cidrs
  public_subnets  = var.public_subnet_cidrs

  # NAT Gateway — single gateway in dev to reduce costs, one-per-AZ in prod
  enable_nat_gateway   = true
  single_nat_gateway   = var.environment == "dev"
  enable_dns_hostnames = true
  enable_dns_support   = true

  # Required tags for EKS to discover subnets
  public_subnet_tags = {
    "kubernetes.io/role/elb"                                        = "1"
    "kubernetes.io/cluster/${var.project_name}-${var.environment}" = "shared"
  }

  private_subnet_tags = {
    "kubernetes.io/role/internal-elb"                               = "1"
    "kubernetes.io/cluster/${var.project_name}-${var.environment}" = "shared"
  }

  tags = var.common_tags
}

# ─────────────────────────────────────────────────────────────────────────────
# EKS Cluster
# ─────────────────────────────────────────────────────────────────────────────
module "eks" {
  source = "./modules/eks"

  cluster_name    = "${var.project_name}-${var.environment}"
  cluster_version = var.cluster_version

  vpc_id     = module.vpc.vpc_id
  subnet_ids = module.vpc.private_subnets

  node_groups = {
    general = {
      instance_types = var.eks_instance_types
      disk_size      = var.eks_disk_size
      min_size       = var.eks_min_nodes
      max_size       = var.eks_max_nodes
      desired_size   = var.eks_desired_nodes
    }
  }

  tags = var.common_tags
}

# ─────────────────────────────────────────────────────────────────────────────
# RDS — PostgreSQL (single instance, multiple databases)
# ─────────────────────────────────────────────────────────────────────────────
module "rds" {
  source = "./modules/rds"

  identifier     = "${var.project_name}-${var.environment}"
  engine_version = var.rds_engine_version
  instance_class = var.rds_instance_class

  allocated_storage     = var.rds_allocated_storage
  max_allocated_storage = var.rds_max_allocated_storage
  multi_az              = var.rds_multi_az
  backup_retention_days = var.rds_backup_retention_days
  deletion_protection   = var.rds_deletion_protection
  master_username       = var.rds_master_username

  vpc_id             = module.vpc.vpc_id
  subnet_ids         = module.vpc.private_subnets
  security_group_ids = [module.eks.node_security_group_id]

  databases = var.rds_databases

  tags = var.common_tags
}

# ─────────────────────────────────────────────────────────────────────────────
# ElastiCache — Redis
# ─────────────────────────────────────────────────────────────────────────────
module "elasticache" {
  source = "./modules/elasticache"

  cluster_id     = "${var.project_name}-${var.environment}"
  engine_version = var.redis_engine_version
  node_type      = var.redis_node_type
  port           = var.redis_port

  automatic_failover        = var.redis_automatic_failover
  num_node_groups           = var.redis_num_node_groups
  replicas_per_node_group   = var.redis_replicas_per_node_group

  vpc_id             = module.vpc.vpc_id
  subnet_ids         = module.vpc.private_subnets
  security_group_ids = [module.eks.node_security_group_id]

  tags = var.common_tags
}

# ─────────────────────────────────────────────────────────────────────────────
# MSK — Apache Kafka
# ─────────────────────────────────────────────────────────────────────────────
module "msk" {
  source = "./modules/msk"

  cluster_name       = "${var.project_name}-${var.environment}"
  kafka_version      = var.kafka_version
  broker_count       = var.kafka_broker_count
  instance_type      = var.kafka_instance_type
  ebs_volume_size    = var.kafka_ebs_volume_size
  monitoring_level   = var.kafka_monitoring_level

  vpc_id             = module.vpc.vpc_id
  subnet_ids         = module.vpc.private_subnets
  security_group_ids = [module.eks.node_security_group_id]

  tags = var.common_tags
}
