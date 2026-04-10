# ─────────────────────────────────────────────────────────────────────────────
# Security Group
# ─────────────────────────────────────────────────────────────────────────────
resource "aws_security_group" "msk" {
  name        = "${var.cluster_name}-msk-sg"
  description = "Security group for ${var.cluster_name} MSK Kafka cluster"
  vpc_id      = var.vpc_id

  # Plaintext (SASL/IAM still uses 9098)
  ingress {
    description     = "Kafka plaintext from allowed SGs"
    from_port       = 9092
    to_port         = 9092
    protocol        = "tcp"
    security_groups = var.security_group_ids
  }

  # TLS
  ingress {
    description     = "Kafka TLS from allowed SGs"
    from_port       = 9094
    to_port         = 9094
    protocol        = "tcp"
    security_groups = var.security_group_ids
  }

  # SASL/IAM
  ingress {
    description     = "Kafka SASL/IAM from allowed SGs"
    from_port       = 9098
    to_port         = 9098
    protocol        = "tcp"
    security_groups = var.security_group_ids
  }

  # ZooKeeper (still required by some Kafka versions)
  ingress {
    description     = "ZooKeeper from allowed SGs"
    from_port       = 2181
    to_port         = 2181
    protocol        = "tcp"
    security_groups = var.security_group_ids
  }

  # Inter-broker communication
  ingress {
    description = "Inter-broker communication"
    from_port   = 9092
    to_port     = 9094
    protocol    = "tcp"
    self        = true
  }

  egress {
    description = "Allow all outbound"
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = merge(var.tags, { Name = "${var.cluster_name}-msk-sg" })

  lifecycle {
    create_before_destroy = true
  }
}

# ─────────────────────────────────────────────────────────────────────────────
# MSK Configuration
# ─────────────────────────────────────────────────────────────────────────────
resource "aws_msk_configuration" "this" {
  name              = "${var.cluster_name}-config"
  kafka_versions    = [var.kafka_version]
  description       = "Kafka broker configuration for ${var.cluster_name}"

  server_properties = <<-EOT
    auto.create.topics.enable=${var.auto_create_topics_enable}
    default.replication.factor=${var.default_replication_factor}
    min.insync.replicas=${var.min_insync_replicas}
    num.partitions=3
    log.retention.hours=${var.log_retention_hours}
    log.segment.bytes=1073741824
    log.retention.check.interval.ms=300000
    zookeeper.session.timeout.ms=18000
    delete.topic.enable=true
    num.recovery.threads.per.data.dir=1
    offsets.topic.replication.factor=2
    transaction.state.log.replication.factor=2
    transaction.state.log.min.isr=1
  EOT
}

# ─────────────────────────────────────────────────────────────────────────────
# CloudWatch Log Group for broker logs
# ─────────────────────────────────────────────────────────────────────────────
resource "aws_cloudwatch_log_group" "msk_broker" {
  name              = "/aws/msk/${var.cluster_name}/broker"
  retention_in_days = 7

  tags = var.tags
}

# ─────────────────────────────────────────────────────────────────────────────
# MSK Cluster
# ─────────────────────────────────────────────────────────────────────────────
resource "aws_msk_cluster" "this" {
  cluster_name           = var.cluster_name
  kafka_version          = var.kafka_version
  number_of_broker_nodes = var.broker_count

  broker_node_group_info {
    instance_type   = var.instance_type
    client_subnets  = slice(var.subnet_ids, 0, min(length(var.subnet_ids), var.broker_count))
    security_groups = [aws_security_group.msk.id]

    storage_info {
      ebs_storage_info {
        volume_size = var.ebs_volume_size
        provisioned_throughput {
          enabled           = false
        }
      }
    }

    connectivity_info {
      public_access {
        type = "DISABLED"
      }
    }
  }

  configuration_info {
    arn      = aws_msk_configuration.this.arn
    revision = aws_msk_configuration.this.latest_revision
  }

  # Client authentication
  client_authentication {
    sasl {
      iam   = var.sasl_iam_enabled
      scram = var.sasl_scram_enabled
    }
    tls {
      certificate_authority_arns = []
    }
    unauthenticated = !var.sasl_iam_enabled && !var.sasl_scram_enabled && !var.client_tls_enabled
  }

  # Encryption
  encryption_info {
    encryption_in_transit {
      client_broker = var.client_tls_enabled ? "TLS" : "TLS_PLAINTEXT"
      in_cluster    = true
    }
  }

  # Monitoring
  enhanced_monitoring = var.monitoring_level

  open_monitoring {
    prometheus {
      jmx_exporter {
        enabled_in_broker = true
      }
      node_exporter {
        enabled_in_broker = true
      }
    }
  }

  logging_info {
    broker_logs {
      cloudwatch_logs {
        enabled   = true
        log_group = aws_cloudwatch_log_group.msk_broker.name
      }
      firehose {
        enabled = false
      }
      s3 {
        enabled = false
      }
    }
  }

  tags = merge(var.tags, { Name = var.cluster_name })

  lifecycle {
    ignore_changes = [
      # Avoid replacement when broker count is scaled
      broker_node_group_info[0].client_subnets,
    ]
  }
}
