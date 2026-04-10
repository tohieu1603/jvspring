# ─────────────────────────────────────────────────────────────────────────────
# Dev environment — cost-optimised, minimal redundancy
# ─────────────────────────────────────────────────────────────────────────────

project_name = "microservices-platform"
environment  = "dev"
region       = "ap-southeast-1" # Singapore — closest to Vietnam

# ─── Network ──────────────────────────────────────────────────────────────────
vpc_cidr             = "10.0.0.0/16"
availability_zones   = ["ap-southeast-1a", "ap-southeast-1b", "ap-southeast-1c"]
private_subnet_cidrs = ["10.0.1.0/24", "10.0.2.0/24", "10.0.3.0/24"]
public_subnet_cidrs  = ["10.0.101.0/24", "10.0.102.0/24", "10.0.103.0/24"]

# ─── EKS ──────────────────────────────────────────────────────────────────────
cluster_version    = "1.29"
eks_instance_types = ["t3.medium"]
eks_min_nodes      = 2
eks_max_nodes      = 4
eks_desired_nodes  = 2
eks_disk_size      = 50

# ─── RDS ──────────────────────────────────────────────────────────────────────
rds_engine_version        = "16.1"
rds_instance_class        = "db.t3.medium"
rds_allocated_storage     = 20
rds_max_allocated_storage = 50
rds_multi_az              = false
rds_backup_retention_days = 3
rds_deletion_protection   = false

# ─── ElastiCache (Redis) ───────────────────────────────────────────────────────
redis_engine_version          = "7.0"
redis_node_type               = "cache.t3.micro"
redis_automatic_failover      = false
redis_num_node_groups         = 1
redis_replicas_per_node_group = 0 # single node in dev to save cost

# ─── MSK (Kafka) ──────────────────────────────────────────────────────────────
kafka_version          = "3.6.0"
kafka_broker_count     = 2
kafka_instance_type    = "kafka.t3.small"
kafka_ebs_volume_size  = 50
kafka_monitoring_level = "DEFAULT"

# ─── Common Tags ──────────────────────────────────────────────────────────────
common_tags = {
  Project     = "microservices-platform"
  Environment = "dev"
  ManagedBy   = "Terraform"
  Owner       = "platform-team"
}
