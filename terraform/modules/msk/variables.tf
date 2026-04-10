variable "cluster_name" {
  description = "Name of the MSK Kafka cluster"
  type        = string
}

variable "kafka_version" {
  description = "Apache Kafka version"
  type        = string
  default     = "3.6.0"
}

variable "broker_count" {
  description = "Total number of broker nodes (must be a multiple of the number of AZs used)"
  type        = number
  default     = 2
}

variable "instance_type" {
  description = "EC2 instance type for MSK brokers (e.g., kafka.t3.small)"
  type        = string
  default     = "kafka.t3.small"
}

variable "ebs_volume_size" {
  description = "EBS volume size per broker in GiB"
  type        = number
  default     = 100
}

variable "monitoring_level" {
  description = "Kafka enhanced monitoring level (DEFAULT, PER_BROKER, PER_TOPIC_PER_BROKER, PER_TOPIC_PER_PARTITION)"
  type        = string
  default     = "DEFAULT"

  validation {
    condition     = contains(["DEFAULT", "PER_BROKER", "PER_TOPIC_PER_BROKER", "PER_TOPIC_PER_PARTITION"], var.monitoring_level)
    error_message = "monitoring_level must be DEFAULT, PER_BROKER, PER_TOPIC_PER_BROKER, or PER_TOPIC_PER_PARTITION."
  }
}

variable "vpc_id" {
  description = "VPC ID where the MSK cluster will be created"
  type        = string
}

variable "subnet_ids" {
  description = "List of subnet IDs for broker placement (count must match broker_count or be a divisor)"
  type        = list(string)
}

variable "security_group_ids" {
  description = "Additional security group IDs allowed to connect to MSK (e.g., EKS node SG)"
  type        = list(string)
  default     = []
}

variable "client_tls_enabled" {
  description = "Enable TLS encryption for Kafka clients"
  type        = bool
  default     = false
}

variable "sasl_scram_enabled" {
  description = "Enable SASL/SCRAM authentication for Kafka clients"
  type        = bool
  default     = false
}

variable "sasl_iam_enabled" {
  description = "Enable SASL/IAM authentication for Kafka clients"
  type        = bool
  default     = true
}

variable "auto_create_topics_enable" {
  description = "Allow clients to create topics automatically"
  type        = bool
  default     = false
}

variable "default_replication_factor" {
  description = "Default replication factor for auto-created topics"
  type        = number
  default     = 2
}

variable "min_insync_replicas" {
  description = "Minimum number of in-sync replicas required for a successful write"
  type        = number
  default     = 1
}

variable "log_retention_hours" {
  description = "Default message retention period in hours"
  type        = number
  default     = 168 # 7 days
}

variable "tags" {
  description = "Tags to apply to all resources in this module"
  type        = map(string)
  default     = {}
}
