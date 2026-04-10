variable "project_name" {
  description = "Name of the project, used as a prefix for all resources"
  type        = string
  default     = "microservices-platform"
}

variable "environment" {
  description = "Deployment environment (dev, staging, prod)"
  type        = string
  default     = "dev"

  validation {
    condition     = contains(["dev", "staging", "prod"], var.environment)
    error_message = "Environment must be one of: dev, staging, prod."
  }
}

variable "region" {
  description = "AWS region for all resources (ap-southeast-1 = Singapore, closest to Vietnam)"
  type        = string
  default     = "ap-southeast-1"
}

variable "vpc_cidr" {
  description = "CIDR block for the VPC"
  type        = string
  default     = "10.0.0.0/16"
}

variable "availability_zones" {
  description = "List of availability zones to use"
  type        = list(string)
  default     = ["ap-southeast-1a", "ap-southeast-1b", "ap-southeast-1c"]
}

variable "private_subnet_cidrs" {
  description = "CIDR blocks for private subnets (one per AZ)"
  type        = list(string)
  default     = ["10.0.1.0/24", "10.0.2.0/24", "10.0.3.0/24"]
}

variable "public_subnet_cidrs" {
  description = "CIDR blocks for public subnets (one per AZ)"
  type        = list(string)
  default     = ["10.0.101.0/24", "10.0.102.0/24", "10.0.103.0/24"]
}

# ─── EKS ──────────────────────────────────────────────────────────────────────

variable "cluster_version" {
  description = "Kubernetes version for the EKS cluster"
  type        = string
  default     = "1.29"
}

variable "eks_instance_types" {
  description = "EC2 instance types for EKS worker nodes"
  type        = list(string)
  default     = ["t3.medium"]
}

variable "eks_min_nodes" {
  description = "Minimum number of worker nodes in the EKS node group"
  type        = number
  default     = 2
}

variable "eks_max_nodes" {
  description = "Maximum number of worker nodes in the EKS node group"
  type        = number
  default     = 4
}

variable "eks_desired_nodes" {
  description = "Desired number of worker nodes in the EKS node group"
  type        = number
  default     = 2
}

variable "eks_disk_size" {
  description = "Root EBS volume size (GiB) for each worker node"
  type        = number
  default     = 50
}

# ─── RDS ──────────────────────────────────────────────────────────────────────

variable "rds_engine_version" {
  description = "PostgreSQL engine version"
  type        = string
  default     = "16.1"
}

variable "rds_instance_class" {
  description = "RDS instance class"
  type        = string
  default     = "db.t3.medium"
}

variable "rds_allocated_storage" {
  description = "Initial allocated storage for RDS in GiB"
  type        = number
  default     = 20
}

variable "rds_max_allocated_storage" {
  description = "Maximum allocated storage for RDS autoscaling in GiB"
  type        = number
  default     = 100
}

variable "rds_multi_az" {
  description = "Enable Multi-AZ for RDS (recommended for prod)"
  type        = bool
  default     = false
}

variable "rds_backup_retention_days" {
  description = "Number of days to retain automated RDS backups"
  type        = number
  default     = 7
}

variable "rds_deletion_protection" {
  description = "Protect the RDS instance from accidental deletion"
  type        = bool
  default     = false
}

variable "rds_master_username" {
  description = "Master username for the RDS PostgreSQL instance"
  type        = string
  default     = "postgres"
  sensitive   = true
}

variable "rds_databases" {
  description = "List of application databases to create inside the RDS instance"
  type        = list(string)
  default = [
    "auth_db", "catalog_db", "inventory_db", "cart_db",
    "order_db", "user_profile_db", "payment_db", "notification_db",
    "review_db", "voucher_db", "shipping_db", "wishlist_db",
    "flash_sale_db", "analytics_db"
  ]
}

# ─── ElastiCache (Redis) ───────────────────────────────────────────────────────

variable "redis_engine_version" {
  description = "Redis engine version"
  type        = string
  default     = "7.0"
}

variable "redis_node_type" {
  description = "ElastiCache node type for Redis"
  type        = string
  default     = "cache.t3.micro"
}

variable "redis_num_cache_nodes" {
  description = "Number of cache nodes in the Redis cluster"
  type        = number
  default     = 1
}

variable "redis_port" {
  description = "Port number for Redis"
  type        = number
  default     = 6379
}

variable "redis_automatic_failover" {
  description = "Enable automatic failover for Redis replication group"
  type        = bool
  default     = false
}

variable "redis_num_node_groups" {
  description = "Number of node groups (shards) for Redis cluster mode"
  type        = number
  default     = 1
}

variable "redis_replicas_per_node_group" {
  description = "Number of replicas per node group for Redis"
  type        = number
  default     = 1
}

# ─── MSK (Kafka) ──────────────────────────────────────────────────────────────

variable "kafka_version" {
  description = "Apache Kafka version for MSK cluster"
  type        = string
  default     = "3.6.0"
}

variable "kafka_broker_count" {
  description = "Number of Kafka broker nodes (must be a multiple of the number of AZs)"
  type        = number
  default     = 2
}

variable "kafka_instance_type" {
  description = "EC2 instance type for MSK Kafka brokers"
  type        = string
  default     = "kafka.t3.small"
}

variable "kafka_ebs_volume_size" {
  description = "EBS volume size per Kafka broker in GiB"
  type        = number
  default     = 100
}

variable "kafka_monitoring_level" {
  description = "Kafka enhanced monitoring level (DEFAULT, PER_BROKER, PER_TOPIC_PER_BROKER, PER_TOPIC_PER_PARTITION)"
  type        = string
  default     = "DEFAULT"
}

# ─── Common ───────────────────────────────────────────────────────────────────

variable "common_tags" {
  description = "Common tags applied to every resource"
  type        = map(string)
  default = {
    Project     = "microservices-platform"
    ManagedBy   = "Terraform"
    Environment = "dev"
  }
}
