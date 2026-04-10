terraform {
  backend "s3" {
    bucket         = "microservices-platform-tfstate-dev"
    key            = "dev/terraform.tfstate"
    region         = "ap-southeast-1"
    encrypt        = true
    dynamodb_table = "microservices-platform-tfstate-lock-dev"

    # Optional: server-side encryption with a KMS key
    # kms_key_id = "alias/terraform-state-key"
  }
}
