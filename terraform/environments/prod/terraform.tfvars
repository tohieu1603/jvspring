# ─────────────────────────────────────────────────────────────────────────────
# Prod environment — high availability, Multi-AZ, larger instances
# ─────────────────────────────────────────────────────────────────────────────

project_name = "microservices-platform"
environment  = "prod"
region       = "ap-southeast-1" # Singapore — closest to Vietnam

# ─── Network ──────────────────────────────────────────────────────────────────
vpc_cidr             = "10.1.0.0/16" # separate CIDR from dev to allow VPC peering
availability_zones   = ["ap-southeast-1a", "ap-southeast-1b", "ap-southeast-1c"]
private_subnet_cidrs = ["10.1.1.0/24", "10.1.2.0/24", "10.1.3.0/24"]
public_subnet_cidrs  = ["10.1.101.0/24", "10.1.102.0/24", "10.1.103.0/24"]

# ─── EKS ──────────────────────────────────────────────────────────────────────
cluster_version    = "1.29"
eks_instance_types = ["m5.xlarge"]
eks_min_nodes      = 3
eks_max_nodes      = 12
eks_desired_nodes  = 6
eks_disk_size      = 100

# ─── RDS ──────────────────────────────────────────────────────────────────────
rds_engine_version        = "16.1"
rds_instance_class        = "db.r6g.xlarge"
rds_allocated_storage     = 100
rds_max_allocated_storage = 500
rds_multi_az              = true  # standby replica in a second AZ
rds_backup_retention_days = 30
rds_deletion_protection   = true

# ─── ElastiCache (Redis) ───────────────────────────────────────────────────────
redis_engine_version          = "7.0"
redis_node_type               = "cache.r6g.large"
redis_automatic_failover      = true
redis_num_node_groups         = 2   # cluster mode with 2 shards
redis_replicas_per_node_group = 2   # 2 replicas per shard = 6 nodes total

# ─── MSK (Kafka) ──────────────────────────────────────────────────────────────
kafka_version          = "3.6.0"
kafka_broker_count     = 6           # 2 brokers per AZ across 3 AZs
kafka_instance_type    = "kafka.m5.large"
kafka_ebs_volume_size  = 1000
kafka_monitoring_level = "PER_BROKER"

# ─── Common Tags ──────────────────────────────────────────────────────────────
common_tags = {
  Project     = "microservices-platform"
  Environment = "prod"
  ManagedBy   = "Terraform"
  Owner       = "platform-team"
  CostCenter  = "engineering"
}
