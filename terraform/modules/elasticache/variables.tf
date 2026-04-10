variable "cluster_id" {
  description = "Identifier for the ElastiCache replication group (max 40 chars)"
  type        = string
}

variable "description" {
  description = "Human-readable description of the replication group"
  type        = string
  default     = "Redis replication group for microservices"
}

variable "engine_version" {
  description = "Redis engine version"
  type        = string
  default     = "7.0"
}

variable "node_type" {
  description = "ElastiCache node type (e.g., cache.t3.micro)"
  type        = string
  default     = "cache.t3.micro"
}

variable "port" {
  description = "Port number for Redis"
  type        = number
  default     = 6379
}

variable "automatic_failover" {
  description = "Enable automatic failover (requires num_node_groups >= 1 and replicas_per_node_group >= 1)"
  type        = bool
  default     = false
}

variable "multi_az_enabled" {
  description = "Enable Multi-AZ for the replication group"
  type        = bool
  default     = false
}

variable "num_node_groups" {
  description = "Number of node groups (shards) — set > 1 to enable cluster mode"
  type        = number
  default     = 1
}

variable "replicas_per_node_group" {
  description = "Number of replica nodes per shard"
  type        = number
  default     = 1
}

variable "snapshot_retention_limit" {
  description = "Number of days to retain automatic cache cluster snapshots"
  type        = number
  default     = 1
}

variable "snapshot_window" {
  description = "Daily time range during which ElastiCache begins taking a daily snapshot"
  type        = string
  default     = "05:00-06:00"
}

variable "maintenance_window" {
  description = "Weekly time range for maintenance (ddd:hh24:mi-ddd:hh24:mi)"
  type        = string
  default     = "sun:06:00-sun:07:00"
}

variable "at_rest_encryption_enabled" {
  description = "Enable encryption at rest"
  type        = bool
  default     = true
}

variable "transit_encryption_enabled" {
  description = "Enable in-transit encryption (TLS)"
  type        = bool
  default     = true
}

variable "vpc_id" {
  description = "VPC ID where the ElastiCache cluster will be created"
  type        = string
}

variable "subnet_ids" {
  description = "List of subnet IDs for the cache subnet group"
  type        = list(string)
}

variable "security_group_ids" {
  description = "Additional security group IDs allowed to connect to Redis (e.g., EKS node SG)"
  type        = list(string)
  default     = []
}

variable "tags" {
  description = "Tags to apply to all resources in this module"
  type        = map(string)
  default     = {}
}
