output "cluster_arn" {
  description = "ARN of the MSK Kafka cluster"
  value       = aws_msk_cluster.this.arn
}

output "cluster_name" {
  description = "Name of the MSK Kafka cluster"
  value       = aws_msk_cluster.this.cluster_name
}

output "cluster_uuid" {
  description = "UUID of the MSK Kafka cluster"
  value       = aws_msk_cluster.this.cluster_uuid
}

output "bootstrap_brokers_plaintext" {
  description = "Plaintext bootstrap broker string (PLAINTEXT listener)"
  value       = aws_msk_cluster.this.bootstrap_brokers
}

output "bootstrap_brokers_tls" {
  description = "TLS bootstrap broker string (SSL listener)"
  value       = aws_msk_cluster.this.bootstrap_brokers_tls
}

output "bootstrap_brokers_sasl_iam" {
  description = "SASL/IAM bootstrap broker string"
  value       = aws_msk_cluster.this.bootstrap_brokers_sasl_iam
}

output "zookeeper_connect_string" {
  description = "ZooKeeper connection string for the MSK cluster"
  value       = aws_msk_cluster.this.zookeeper_connect_string
}

output "security_group_id" {
  description = "Security group ID of the MSK cluster"
  value       = aws_security_group.msk.id
}

output "configuration_arn" {
  description = "ARN of the MSK cluster configuration"
  value       = aws_msk_configuration.this.arn
}

output "broker_log_group_name" {
  description = "CloudWatch log group name for MSK broker logs"
  value       = aws_cloudwatch_log_group.msk_broker.name
}
