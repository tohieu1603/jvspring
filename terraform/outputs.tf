# ─────────────────────────────────────────────────────────────────────────────
# VPC Outputs
# ─────────────────────────────────────────────────────────────────────────────
output "vpc_id" {
  description = "ID of the VPC"
  value       = module.vpc.vpc_id
}

output "vpc_cidr_block" {
  description = "CIDR block of the VPC"
  value       = module.vpc.vpc_cidr_block
}

output "private_subnet_ids" {
  description = "List of private subnet IDs"
  value       = module.vpc.private_subnets
}

output "public_subnet_ids" {
  description = "List of public subnet IDs"
  value       = module.vpc.public_subnets
}

# ─────────────────────────────────────────────────────────────────────────────
# EKS Outputs
# ─────────────────────────────────────────────────────────────────────────────
output "eks_cluster_name" {
  description = "Name of the EKS cluster"
  value       = module.eks.cluster_name
}

output "eks_cluster_endpoint" {
  description = "Endpoint URL of the EKS Kubernetes API server"
  value       = module.eks.cluster_endpoint
}

output "eks_cluster_arn" {
  description = "ARN of the EKS cluster"
  value       = module.eks.cluster_arn
}

output "eks_cluster_certificate_authority_data" {
  description = "Base64-encoded CA certificate for the EKS cluster"
  value       = module.eks.cluster_certificate_authority_data
  sensitive   = true
}

output "eks_node_security_group_id" {
  description = "Security group ID attached to EKS worker nodes"
  value       = module.eks.node_security_group_id
}

output "eks_oidc_provider_arn" {
  description = "ARN of the OIDC provider for IRSA (IAM Roles for Service Accounts)"
  value       = module.eks.oidc_provider_arn
}

# ─────────────────────────────────────────────────────────────────────────────
# RDS Outputs
# ─────────────────────────────────────────────────────────────────────────────
output "rds_endpoint" {
  description = "Connection endpoint for the RDS PostgreSQL instance"
  value       = module.rds.db_instance_endpoint
}

output "rds_port" {
  description = "Port the RDS instance is listening on"
  value       = module.rds.db_instance_port
}

output "rds_identifier" {
  description = "Identifier of the RDS instance"
  value       = module.rds.db_instance_identifier
}

output "rds_master_username" {
  description = "Master username for the RDS instance"
  value       = module.rds.db_instance_username
  sensitive   = true
}

output "rds_master_password_secret_arn" {
  description = "ARN of the Secrets Manager secret holding the RDS master password"
  value       = module.rds.db_master_password_secret_arn
  sensitive   = true
}

# ─────────────────────────────────────────────────────────────────────────────
# ElastiCache (Redis) Outputs
# ─────────────────────────────────────────────────────────────────────────────
output "redis_primary_endpoint" {
  description = "Primary endpoint address for the Redis replication group"
  value       = module.elasticache.primary_endpoint_address
}

output "redis_reader_endpoint" {
  description = "Reader endpoint address for the Redis replication group"
  value       = module.elasticache.reader_endpoint_address
}

output "redis_port" {
  description = "Port the Redis cluster is listening on"
  value       = module.elasticache.port
}

# ─────────────────────────────────────────────────────────────────────────────
# MSK (Kafka) Outputs
# ─────────────────────────────────────────────────────────────────────────────
output "msk_cluster_arn" {
  description = "ARN of the MSK Kafka cluster"
  value       = module.msk.cluster_arn
}

output "msk_bootstrap_brokers_plaintext" {
  description = "Plaintext bootstrap broker connection string"
  value       = module.msk.bootstrap_brokers_plaintext
}

output "msk_bootstrap_brokers_tls" {
  description = "TLS bootstrap broker connection string"
  value       = module.msk.bootstrap_brokers_tls
}

output "msk_zookeeper_connect_string" {
  description = "ZooKeeper connection string for the MSK cluster"
  value       = module.msk.zookeeper_connect_string
}

# ─────────────────────────────────────────────────────────────────────────────
# Convenience: kubeconfig update command
# ─────────────────────────────────────────────────────────────────────────────
output "configure_kubectl" {
  description = "Run this command to configure kubectl for the EKS cluster"
  value       = "aws eks update-kubeconfig --region ${var.region} --name ${module.eks.cluster_name}"
}
