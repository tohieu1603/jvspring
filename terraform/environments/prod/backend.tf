terraform {
  backend "s3" {
    bucket         = "microservices-platform-tfstate-prod"
    key            = "prod/terraform.tfstate"
    region         = "ap-southeast-1"
    encrypt        = true
    dynamodb_table = "microservices-platform-tfstate-lock-prod"

    # Recommended: use a dedicated KMS key for prod state encryption
    # kms_key_id = "alias/terraform-state-key-prod"
  }
}
