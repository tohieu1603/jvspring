# ─────────────────────────────────────────────────────────────────────────────
# EKS Cluster — backed by terraform-aws-modules/eks/aws
# ─────────────────────────────────────────────────────────────────────────────
module "eks" {
  source  = "terraform-aws-modules/eks/aws"
  version = "~> 20.0"

  cluster_name    = var.cluster_name
  cluster_version = var.cluster_version

  vpc_id     = var.vpc_id
  subnet_ids = var.subnet_ids

  # Make the API server reachable from outside (dev convenience; lock down in prod)
  cluster_endpoint_public_access       = var.cluster_endpoint_public_access
  cluster_endpoint_public_access_cidrs = var.cluster_endpoint_public_access_cidrs

  # Automatically grant the IAM identity that runs Terraform cluster-admin access
  enable_cluster_creator_admin_permissions = var.enable_cluster_creator_admin_permissions

  # Enable IRSA (IAM Roles for Service Accounts) — required by most AWS add-ons
  enable_irsa = true

  # Managed node groups
  eks_managed_node_groups = {
    for name, cfg in var.node_groups : name => {
      instance_types = cfg.instance_types
      disk_size      = cfg.disk_size

      min_size     = cfg.min_size
      max_size     = cfg.max_size
      desired_size = cfg.desired_size

      labels = cfg.labels
      taints = cfg.taints

      # Use AL2023 as the AMI family
      ami_type = "AL2023_x86_64_STANDARD"

      update_config = {
        max_unavailable_percentage = 33
      }
    }
  }

  # Core cluster add-ons
  cluster_addons = {
    coredns = {
      most_recent = true
    }
    kube-proxy = {
      most_recent = true
    }
    vpc-cni = {
      most_recent = true
    }
    aws-ebs-csi-driver = {
      most_recent              = true
      service_account_role_arn = module.ebs_csi_irsa_role.iam_role_arn
    }
  }

  tags = var.tags
}

# ─────────────────────────────────────────────────────────────────────────────
# IRSA role for the EBS CSI driver
# ─────────────────────────────────────────────────────────────────────────────
module "ebs_csi_irsa_role" {
  source  = "terraform-aws-modules/iam/aws//modules/iam-role-for-service-accounts-eks"
  version = "~> 5.0"

  role_name             = "${var.cluster_name}-ebs-csi"
  attach_ebs_csi_policy = true

  oidc_providers = {
    ex = {
      provider_arn               = module.eks.oidc_provider_arn
      namespace_service_accounts = ["kube-system:ebs-csi-controller-sa"]
    }
  }

  tags = var.tags
}
