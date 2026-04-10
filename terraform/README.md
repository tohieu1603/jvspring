# Microservices Platform — Terraform Infrastructure

Provisions the AWS infrastructure for the microservices platform on EKS.

## Architecture Overview

```
ap-southeast-1 (Singapore)
├── VPC  10.0.0.0/16
│   ├── Public subnets  (3 AZs) — Load Balancers
│   └── Private subnets (3 AZs) — EKS nodes, RDS, Redis, Kafka
├── EKS  1.29  — Managed node groups (AL2023)
├── RDS  PostgreSQL 16 — Single instance, 14 application databases
├── ElastiCache Redis 7.0 — Replication group
└── MSK  Kafka 3.6.0 — Multi-AZ broker cluster
```

## Directory Structure

```
terraform/
├── main.tf            # Root module — wires VPC + all child modules
├── variables.tf       # All input variable declarations with defaults
├── outputs.tf         # Root-level outputs
├── providers.tf       # AWS, Kubernetes and Helm provider configuration
├── versions.tf        # Terraform and provider version constraints
├── modules/
│   ├── eks/           # EKS cluster + managed node groups + EBS CSI
│   ├── rds/           # RDS PostgreSQL + subnet group + security group
│   ├── elasticache/   # Redis replication group + subnet group
│   └── msk/           # MSK Kafka cluster + configuration
└── environments/
    ├── dev/           # Dev tfvars + S3 backend config
    └── prod/          # Prod tfvars + S3 backend config
```

## Prerequisites

| Tool          | Minimum version |
|---------------|-----------------|
| Terraform     | >= 1.6          |
| AWS CLI       | >= 2.x          |
| kubectl       | >= 1.29         |
| psql          | >= 15 (for DB provisioner) |

IAM permissions required: EKS, EC2, RDS, ElastiCache, MSK, IAM, Secrets Manager, CloudWatch.

## Bootstrap (first-time only)

The S3 backend bucket and DynamoDB lock table must exist before running `terraform init`.

```bash
# Replace <env> with dev or prod
ENV=dev
REGION=ap-southeast-1

aws s3api create-bucket \
  --bucket microservices-platform-tfstate-${ENV} \
  --region ${REGION} \
  --create-bucket-configuration LocationConstraint=${REGION}

aws s3api put-bucket-versioning \
  --bucket microservices-platform-tfstate-${ENV} \
  --versioning-configuration Status=Enabled

aws dynamodb create-table \
  --table-name microservices-platform-tfstate-lock-${ENV} \
  --attribute-definitions AttributeName=LockID,AttributeType=S \
  --key-schema AttributeName=LockID,KeyType=HASH \
  --billing-mode PAY_PER_REQUEST \
  --region ${REGION}
```

## Usage

```bash
# Initialise with environment-specific backend
terraform init -backend-config=environments/dev/backend.tf

# Preview changes
terraform plan -var-file=environments/dev/terraform.tfvars

# Apply
terraform apply -var-file=environments/dev/terraform.tfvars

# Configure kubectl
aws eks update-kubeconfig \
  --region ap-southeast-1 \
  --name microservices-platform-dev

# Destroy (dev only — prod has deletion_protection=true)
terraform destroy -var-file=environments/dev/terraform.tfvars
```

## Module Reference

### `modules/eks`

| Variable | Default | Description |
|---|---|---|
| `cluster_name` | — | EKS cluster name |
| `cluster_version` | `1.29` | Kubernetes version |
| `node_groups` | — | Map of managed node group configs |

Outputs: `cluster_endpoint`, `cluster_certificate_authority_data`, `node_security_group_id`, `oidc_provider_arn`

### `modules/rds`

| Variable | Default | Description |
|---|---|---|
| `identifier` | — | RDS instance identifier |
| `instance_class` | `db.t3.medium` | Instance type |
| `multi_az` | `false` | Enable Multi-AZ standby |
| `databases` | (14 app DBs) | List of databases to create |

Outputs: `db_instance_endpoint`, `db_master_password_secret_arn`

### `modules/elasticache`

| Variable | Default | Description |
|---|---|---|
| `cluster_id` | — | Replication group identifier |
| `node_type` | `cache.t3.micro` | Cache node type |
| `num_node_groups` | `1` | Shards (>1 = cluster mode) |
| `replicas_per_node_group` | `1` | Replicas per shard |

Outputs: `primary_endpoint_address`, `reader_endpoint_address`

### `modules/msk`

| Variable | Default | Description |
|---|---|---|
| `cluster_name` | — | MSK cluster name |
| `kafka_version` | `3.6.0` | Kafka version |
| `broker_count` | `2` | Total broker nodes |
| `instance_type` | `kafka.t3.small` | Broker instance type |

Outputs: `bootstrap_brokers_sasl_iam`, `bootstrap_brokers_tls`, `zookeeper_connect_string`

## Cost Estimates (ap-southeast-1)

| Resource | Dev/month | Prod/month |
|---|---|---|
| EKS cluster | ~$73 | ~$73 |
| EC2 nodes (t3.medium x2) | ~$60 | ~$840 (m5.xlarge x6) |
| NAT Gateway | ~$32 | ~$96 (3 AZs) |
| RDS db.t3.medium | ~$55 | ~$420 (r6g.xlarge Multi-AZ) |
| ElastiCache cache.t3.micro | ~$12 | ~$500 (r6g.large x6) |
| MSK kafka.t3.small x2 | ~$110 | ~$1,200 (m5.large x6) |
| **Total (approx)** | **~$342** | **~$3,129** |

Costs are estimates; actual billing depends on traffic, storage, and data transfer.

## Security Notes

- All data stores (RDS, Redis, MSK) are in private subnets only.
- Secrets (DB password, Redis auth token) are stored in AWS Secrets Manager.
- EKS IRSA is enabled — pods get fine-grained IAM roles, not node-level credentials.
- MSK defaults to SASL/IAM auth; plaintext access is blocked by default.
- Encrypt-at-rest and encrypt-in-transit are enabled for Redis and MSK.
