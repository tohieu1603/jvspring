# Hướng Dẫn Triển Khai Hệ Thống Microservices Platform

> **Phiên bản tài liệu:** 1.0.0
> **Cập nhật lần cuối:** 18/03/2026
> **Đối tượng:** Developer / DevOps Engineer
> **Ngôn ngữ:** Java 21 · Spring Boot 3 · Docker · Kubernetes · Terraform

---

## Mục Lục

1. [Tổng Quan Kiến Trúc Hệ Thống](#1-tổng-quan-kiến-trúc-hệ-thống)
2. [Yêu Cầu Hệ Thống](#2-yêu-cầu-hệ-thống)
3. [Hướng Dẫn Chạy Local (Development)](#3-hướng-dẫn-chạy-local-development)
4. [Hướng Dẫn Docker Deployment](#4-hướng-dẫn-docker-deployment)
5. [Hướng Dẫn Kubernetes Deployment](#5-hướng-dẫn-kubernetes-deployment)
6. [Hướng Dẫn CI/CD](#6-hướng-dẫn-cicd)
7. [Hướng Dẫn Terraform (AWS)](#7-hướng-dẫn-terraform-aws)
8. [Hướng Dẫn Monitoring & Observability](#8-hướng-dẫn-monitoring--observability)
9. [Hướng Dẫn Load Testing](#9-hướng-dẫn-load-testing)
10. [Bảng Port Mapping Đầy Đủ](#10-bảng-port-mapping-đầy-đủ)
11. [Tài Khoản Mặc Định](#11-tài-khoản-mặc-định)
12. [Troubleshooting](#12-troubleshooting)
13. [Cấu Trúc Thư Mục Dự Án](#13-cấu-trúc-thư-mục-dự-án)

---

## 1. Tổng Quan Kiến Trúc Hệ Thống

### 1.1 Sơ Đồ Kiến Trúc Tổng Thể

```
                              ┌─────────────────────────────────────────────────────────┐
                              │                   INTERNET / CLIENT                      │
                              │          (Browser · Mobile · External APIs)              │
                              └───────────────────────┬─────────────────────────────────┘
                                                       │  HTTPS / REST
                                                       ▼
                              ┌────────────────────────────────────────────────────────┐
                              │              API GATEWAY  :8080                        │
                              │   • Rate Limiting (Redis)  • JWT Validation            │
                              │   • Load Balancing         • Circuit Breaker           │
                              │   • Routing                • Swagger Aggregator        │
                              └──┬──────────────────────────────────────────────┬──────┘
                                 │ Service Discovery (Eureka :8761)              │
          ┌──────────────────────┼───────────────────────────────┐              │
          │                      │                               │              │
          ▼                      ▼                               ▼              ▼
  ┌───────────────┐    ┌──────────────────┐           ┌──────────────────┐  ┌───────────────────┐
  │ Auth Service  │    │ Catalog Service  │           │ Order Service    │  │ Search Service    │
  │   :8081/:9091 │    │   :8083          │           │   :8086          │  │   :8093           │
  │ (PostgreSQL)  │    │ (PostgreSQL+     │           │ (PostgreSQL+     │  │ (Elasticsearch)   │
  └───────────────┘    │  Redis+Kafka)    │           │  Redis+Kafka)    │  └───────────────────┘
                       └──────────────────┘           └──────────────────┘
          │                      │                               │
          └──────────────────────┴───────────────────────────────┘
                                 │
         ┌───────────────────────┼──────────────────────────────────────────────┐
         │                       │                                              │
         ▼                       ▼                                              ▼
  ┌─────────────┐      ┌──────────────────┐                          ┌─────────────────────┐
  │  gRPC Bus   │      │   Kafka Broker   │                          │  Shared Databases   │
  │ (Sync RPC)  │      │   :9092 (Async)  │                          │  (PostgreSQL x 14)  │
  │ Auth  :9091 │      │  Topics:         │                          │  Redis  :6379       │
  │ Inventory   │      │  • order-created │                          │  Elasticsearch      │
  │   :9084     │      │  • payment-done  │                          │  :9200              │
  │ Cart  :9085 │      │  • stock-updated │                          └─────────────────────┘
  └─────────────┘      │  • notification  │
                       │  • analytics     │
                       └──────────────────┘

  ┌─────────────────────────────────────────────────────────────────────────────────────┐
  │                        MICROSERVICES (16 Business Services)                         │
  ├──────────────┬──────────────┬──────────────┬──────────────┬────────────────────────┤
  │ Auth :8081   │ Catalog:8083 │Inventory:8084│  Cart :8085  │    Order :8086         │
  │ UserProf:8087│ Payment:8088 │ Notif  :8089 │ Review :8090 │    Voucher:8091        │
  │ Shipping:8092│ Search :8093 │Wishlist:8094 │FlashSale:8095│  Analytics:8096        │
  │Recommend:8097│              │              │              │                        │
  └──────────────┴──────────────┴──────────────┴──────────────┴────────────────────────┘

  ┌─────────────────────────────────────────────────────────────────────────────────────┐
  │                     MONITORING & OBSERVABILITY STACK                                │
  │  Prometheus :9090 → Grafana :3000    Elasticsearch :9200 → Kibana :5601            │
  │  Alertmanager :9093                  Filebeat (log shipper)                        │
  └─────────────────────────────────────────────────────────────────────────────────────┘
```

### 1.2 Danh Sách 18 Services

| STT | Service | Mô Tả | Port REST | Port gRPC |
|-----|---------|--------|-----------|-----------|
| 1 | `api-gateway` | Cổng vào duy nhất, routing, rate-limit, JWT | 8080 | - |
| 2 | `eureka-server` | Service Discovery (Spring Eureka) | 8761 | - |
| 3 | `auth-service` | Xác thực, phân quyền, JWT issuing | 8081 | 9091 |
| 4 | `catalog-service` | Quản lý sản phẩm, danh mục | 8083 | - |
| 5 | `inventory-service` | Quản lý tồn kho | 8084 | 9084 |
| 6 | `cart-service` | Giỏ hàng người dùng | 8085 | 9085 |
| 7 | `order-service` | Đặt hàng, quản lý đơn hàng | 8086 | - |
| 8 | `user-profile-service` | Thông tin hồ sơ người dùng | 8087 | - |
| 9 | `payment-service` | Xử lý thanh toán | 8088 | - |
| 10 | `notification-service` | Gửi email / push notification | 8089 | - |
| 11 | `review-service` | Đánh giá sản phẩm (AI moderation) | 8090 | - |
| 12 | `voucher-service` | Quản lý mã giảm giá | 8091 | - |
| 13 | `shipping-service` | Quản lý vận chuyển | 8092 | - |
| 14 | `search-service` | Tìm kiếm toàn văn (Elasticsearch + AI) | 8093 | - |
| 15 | `wishlist-service` | Danh sách yêu thích | 8094 | - |
| 16 | `flash-sale-service` | Flash sale, countdown, stock reserve | 8095 | - |
| 17 | `analytics-service` | Phân tích dữ liệu, báo cáo | 8096 | - |
| 18 | `recommendation-service` | Gợi ý sản phẩm (AI-powered) | 8097 | - |

### 1.3 Các Kiểu Giao Tiếp

```
┌─────────────────────────────────────────────────────────────────┐
│                   COMMUNICATION PATTERNS                        │
│                                                                 │
│  REST (HTTP/JSON)         gRPC (Protobuf)       Kafka (Event)  │
│  ─────────────────        ──────────────────    ─────────────  │
│  External clients    →    Internal sync RPC →   Async events   │
│  API Gateway         →    Auth ←→ Gateway   →   Order created  │
│  Cross-service HTTP  →    Inventory (stock) →   Payment done   │
│                           Cart (checkout)   →   Stock updated  │
│                                             →   Notifications  │
│                                             →   Analytics      │
└─────────────────────────────────────────────────────────────────┘
```

### 1.4 Infrastructure Components

| Component | Image | Vai Trò |
|-----------|-------|---------|
| PostgreSQL 15 (x14) | `postgres:15-alpine` | Database riêng cho từng service |
| Redis 7 | `redis:7-alpine` | Cache, rate limiting, session, flash sale |
| Apache Kafka 3.7 | `apache/kafka:3.7.0` | Message broker (KRaft mode, không cần Zookeeper) |
| Elasticsearch 8.13 | `docker.elastic.co/elasticsearch/...` | Full-text search, log storage |
| pgAdmin 4 | `dpage/pgadmin4` | Quản lý database trực quan |

---

## 2. Yêu Cầu Hệ Thống

### 2.1 Phần Mềm Cần Cài Đặt

#### Bắt Buộc

```bash
# Java 21 (Temurin/OpenJDK)
# macOS
brew install --cask temurin@21

# Ubuntu/Debian
sudo apt install -y openjdk-21-jdk

# Kiểm tra
java -version
# Kết quả mong đợi: openjdk version "21.x.x"
```

```bash
# Maven 3.9+
# macOS
brew install maven

# Ubuntu/Debian
sudo apt install -y maven

# Kiểm tra
mvn -version
# Kết quả mong đợi: Apache Maven 3.9.x
```

```bash
# Docker Desktop (bao gồm Docker Compose v2)
# macOS: https://www.docker.com/products/docker-desktop/
# Ubuntu:
sudo apt install -y docker.io docker-compose-plugin
sudo usermod -aG docker $USER
newgrp docker

# Kiểm tra
docker --version         # Docker version 25.x.x
docker compose version   # Docker Compose version v2.x.x
```

#### Cho Kubernetes

```bash
# kubectl
# macOS
brew install kubectl

# Ubuntu
curl -LO "https://dl.k8s.io/release/$(curl -L -s https://dl.k8s.io/release/stable.txt)/bin/linux/amd64/kubectl"
sudo install -o root -g root -m 0755 kubectl /usr/local/bin/kubectl

# Kiểm tra
kubectl version --client
```

```bash
# Minikube (local Kubernetes)
# macOS
brew install minikube

# Ubuntu
curl -LO https://storage.googleapis.com/minikube/releases/latest/minikube-linux-amd64
sudo install minikube-linux-amd64 /usr/local/bin/minikube
```

#### Cho Load Testing

```bash
# k6
# macOS
brew install k6

# Ubuntu
sudo gpg -k
sudo gpg --no-default-keyring --keyring /usr/share/keyrings/k6-archive-keyring.gpg \
  --keyserver hkp://keyserver.ubuntu.com:80 --recv-keys C5AD17C747E3415A3642D57D77C6C491D6AC1D69
echo "deb [signed-by=/usr/share/keyrings/k6-archive-keyring.gpg] https://dl.k6.io/deb stable main" \
  | sudo tee /etc/apt/sources.list.d/k6.list
sudo apt update && sudo apt install k6
```

#### Cho Terraform / AWS

```bash
# Terraform
# macOS
brew install terraform

# Ubuntu
wget -O- https://apt.releases.hashicorp.com/gpg | gpg --dearmor | sudo tee /usr/share/keyrings/hashicorp-archive-keyring.gpg
echo "deb [signed-by=/usr/share/keyrings/hashicorp-archive-keyring.gpg] https://apt.releases.hashicorp.com $(lsb_release -cs) main" \
  | sudo tee /etc/apt/sources.list.d/hashicorp.list
sudo apt update && sudo apt install terraform

# AWS CLI
# macOS
brew install awscli

# Ubuntu
curl "https://awscli.amazonaws.com/awscli-exe-linux-x86_64.zip" -o "awscliv2.zip"
unzip awscliv2.zip && sudo ./aws/install

# Kiểm tra
terraform version   # Terraform v1.7.x
aws --version       # aws-cli/2.x.x
```

### 2.2 Yêu Cầu Phần Cứng

| Môi Trường | RAM | CPU | Disk | Ghi Chú |
|------------|-----|-----|------|---------|
| **Local Dev** (chỉ infra + 1-2 services) | 8 GB | 4 cores | 20 GB | Khuyến nghị tối thiểu |
| **Local Dev** (toàn bộ hệ thống) | **16 GB** | **4 cores** | **50 GB** | Khuyến nghị tiêu chuẩn |
| **Docker Full Stack** | 32 GB | 8 cores | 100 GB | Để chạy tất cả containers |
| **Minikube K8s** | 16 GB | 6 cores | 50 GB | `--memory 8192 --cpus 4` dành cho Minikube |

> **Lưu ý quan trọng:** Chạy đồng thời 14 PostgreSQL, 18 Java services, Kafka, Redis, và Elasticsearch đòi hỏi ít nhất **16 GB RAM**. Nên đóng các ứng dụng không cần thiết trước khi khởi động.

### 2.3 Bảng Port Tổng Hợp (Xem Thêm Mục 10)

Các port chính cần đảm bảo chưa được chiếm dụng:

```bash
# Kiểm tra port đang dùng (macOS/Linux)
lsof -i :8080,8081,8761,9092,6379,9200,5432 | grep LISTEN

# Hoặc kiểm tra từng port
for port in 8080 8081 8083 8084 8085 8086 8087 8088 8089 8090 8091 8092 8093 8094 8095 8096 8097 8761 9092 6379 9200 5432 5433 5434 5050; do
  lsof -i :$port | grep LISTEN && echo "PORT $port IS IN USE!" || echo "Port $port: free"
done
```

---

## 3. Hướng Dẫn Chạy Local (Development)

### 3.1 Chuẩn Bị Mã Nguồn

```bash
# Clone repository
git clone <repository-url>
cd microservices-platform

# Đảm bảo đang dùng đúng nhánh
git checkout develop
```

### 3.2 Khởi Động Infrastructure

Bước đầu tiên là khởi động toàn bộ infrastructure (databases, message broker, cache, search engine):

```bash
# Khởi động tất cả infrastructure containers
docker compose up -d

# Theo dõi quá trình khởi động
docker compose logs -f --tail=50
```

#### Chi Tiết Các Container Infrastructure

```
┌──────────────────────────────────────────────────────────────────────────┐
│                    INFRASTRUCTURE CONTAINERS                             │
├────────────────────┬──────────────┬──────────────────────────────────────┤
│ Container          │ Port Ngoài   │ Mô Tả                                │
├────────────────────┼──────────────┼──────────────────────────────────────┤
│ auth-db            │ 5432         │ PostgreSQL cho Auth Service          │
│ catalog-db         │ 5434         │ PostgreSQL cho Catalog Service       │
│ user-profile-db    │ 5435         │ PostgreSQL cho User Profile          │
│ payment-db         │ 5436         │ PostgreSQL cho Payment Service       │
│ notification-db    │ 5437         │ PostgreSQL cho Notification          │
│ inventory-db       │ 5438         │ PostgreSQL cho Inventory             │
│ cart-db            │ 5439         │ PostgreSQL cho Cart Service          │
│ order-db           │ 5440         │ PostgreSQL cho Order Service         │
│ review-db          │ 5441         │ PostgreSQL cho Review Service        │
│ voucher-db         │ 5442         │ PostgreSQL cho Voucher               │
│ shipping-db        │ 5443         │ PostgreSQL cho Shipping              │
│ wishlist-db        │ 5444         │ PostgreSQL cho Wishlist              │
│ flash-sale-db      │ 5445         │ PostgreSQL cho Flash Sale            │
│ analytics-db       │ 5446         │ PostgreSQL cho Analytics             │
│ redis              │ 6379         │ Cache, rate-limit, session           │
│ kafka              │ 9092         │ Message broker (KRaft, không ZK)     │
│ elasticsearch      │ 9200         │ Full-text search engine              │
│ pgadmin            │ 5050         │ Database management UI               │
└────────────────────┴──────────────┴──────────────────────────────────────┘
```

#### Kiểm Tra Tất Cả Services Đã Sẵn Sàng

```bash
# Kiểm tra trạng thái tất cả containers
docker compose ps

# Kết quả mong đợi: tất cả STATUS = "Up" hoặc "healthy"

# Kiểm tra từng service quan trọng:

# 1. PostgreSQL (auth-db)
docker exec auth-db pg_isready -U postgres
# Output: /var/run/postgresql:5432 - accepting connections

# 2. Redis
docker exec redis redis-cli ping
# Output: PONG

# 3. Kafka
docker exec kafka /opt/kafka/bin/kafka-topics.sh \
  --bootstrap-server localhost:9092 --list
# Output: (trống hoặc danh sách topics)

# 4. Elasticsearch
curl -s http://localhost:9200/_cluster/health | python3 -m json.tool
# Output: "status": "green" hoặc "yellow"

# 5. Script kiểm tra toàn bộ
for db in 5432 5434 5435 5436 5437 5438 5439 5440 5441 5442 5443 5444 5445 5446; do
  nc -z localhost $db && echo "PostgreSQL :$db OK" || echo "PostgreSQL :$db FAIL"
done
```

### 3.3 Build Tất Cả Services

```bash
# Thiết lập JAVA_HOME đúng phiên bản 21 (macOS)
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH=$JAVA_HOME/bin:$PATH

# Kiểm tra
java -version  # phải là 21.x

# Build tất cả modules (bỏ qua tests để build nhanh)
mvn clean install -DskipTests

# Hoặc build kèm chạy tests
mvn clean install

# Build song song để tăng tốc (dùng 4 threads)
mvn clean install -DskipTests -T 4
```

> **Ubuntu/Linux:** Nếu có nhiều phiên bản Java, sử dụng:
> ```bash
> sudo update-alternatives --config java
> # Chọn số tương ứng với Java 21
> export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
> ```

### 3.4 Thứ Tự Khởi Động Services

**Quan trọng:** Phải khởi động đúng thứ tự để service discovery hoạt động:

```
Bước 1: Eureka Server (Service Registry)
    ↓
Bước 2: Auth Service (xác thực - nhiều service phụ thuộc)
    ↓
Bước 3: Catalog, Inventory, User Profile, Payment... (business services)
    ↓
Bước 4: API Gateway (sau khi các service đã đăng ký với Eureka)
```

#### Cách 1: Chạy Từng Service (Khuyến Nghị Cho Dev)

```bash
# Terminal 1: Eureka Server
cd eureka-server
mvn spring-boot:run
# Chờ thấy: "Started EurekaServerApplication" rồi mới chạy service tiếp theo

# Terminal 2: Auth Service
cd auth-service
mvn spring-boot:run

# Terminal 3: Catalog Service
cd catalog-service
mvn spring-boot:run

# Terminal 4: Inventory Service
cd inventory-service
mvn spring-boot:run

# ... tiếp tục cho các service khác

# Terminal cuối: API Gateway (sau khi tất cả service đã đăng ký)
cd api-gateway
mvn spring-boot:run
```

#### Cách 2: Dùng Script Tiện Lợi

```bash
# Script khởi động tất cả services trong background
chmod +x start.sh
./start.sh

# Dừng tất cả
./stop.sh
```

#### Cách 3: Chạy Nhanh Từng Service Bằng JAR

```bash
# Sau khi build xong, chạy JAR trực tiếp
java -jar eureka-server/target/eureka-server-*.jar &
sleep 20  # Chờ Eureka khởi động

java -jar auth-service/target/auth-service-*.jar &
sleep 10

java -jar catalog-service/target/catalog-service-*.jar &
java -jar inventory-service/target/inventory-service-*.jar &
# ... các service khác

java -jar api-gateway/target/api-gateway-*.jar &
```

### 3.5 Kiểm Tra Hệ Thống Sau Khi Khởi Động

#### Health Check Endpoints

```bash
# API Gateway
curl http://localhost:8080/actuator/health

# Auth Service
curl http://localhost:8081/actuator/health

# Eureka Dashboard
open http://localhost:8761
# Xem danh sách services đã đăng ký

# Kiểm tra tất cả services cùng lúc
for port in 8080 8081 8083 8084 8085 8086 8087 8088 8089 8090 8091 8092 8093 8094 8095 8096 8097 8761; do
  status=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:$port/actuator/health 2>/dev/null)
  echo "Service :$port → HTTP $status"
done
```

#### Swagger UI - Tài Liệu API

```
URL: http://localhost:8080/swagger-ui.html

Các endpoint chính có thể test:
- POST /api/auth/register    → Đăng ký tài khoản
- POST /api/auth/login       → Đăng nhập, lấy JWT token
- GET  /api/products         → Danh sách sản phẩm
- GET  /api/categories       → Danh sách danh mục
- POST /api/cart/items       → Thêm vào giỏ hàng
- POST /api/orders           → Tạo đơn hàng
```

#### Tài Khoản Mặc Định Để Test

```bash
# Đăng nhập bằng tài khoản admin
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "admin123"}'

# Đăng nhập bằng tài khoản user thường
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "user", "password": "user123"}'
```

---

## 4. Hướng Dẫn Docker Deployment

### 4.1 Build Docker Images

Script `build-images.sh` tự động build toàn bộ 18 images:

```bash
# Cú pháp
./build-images.sh [REGISTRY] [VERSION]

# Ví dụ 1: Build với registry mặc định "microservices", tag "latest"
./build-images.sh

# Ví dụ 2: Build với Docker Hub registry cá nhân
./build-images.sh yourdockerhubuser 1.0.0

# Ví dụ 3: Build với tag cụ thể
./build-images.sh microservices 2.1.3-hotfix
```

Script sẽ thực hiện:
1. `mvn package -DskipTests` → build tất cả JAR files
2. `docker build` cho từng service theo thứ tự: `auth-service`, `catalog-service`, `inventory-service`, `cart-service`, `order-service`, `user-profile-service`, `payment-service`, `notification-service`, `review-service`, `voucher-service`, `shipping-service`, `search-service`, `wishlist-service`, `flash-sale-service`, `analytics-service`, `recommendation-service`, `api-gateway`, `eureka-server`

#### Dockerfile Structure (Mẫu Multi-stage Build)

```dockerfile
# Stage 1: Build
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Runtime (image nhỏ hơn)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
ARG BUILD_VERSION=latest
ENV BUILD_VERSION=${BUILD_VERSION}
COPY --from=builder /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

#### Kiểm Tra Images Đã Build

```bash
docker images | grep microservices
# Kết quả mong đợi (18 images):
# microservices/auth-service         latest    abc123...   5 minutes ago   280MB
# microservices/catalog-service      latest    def456...   4 minutes ago   265MB
# ... (16 images còn lại)
```

### 4.2 Push Images Lên Docker Hub

```bash
# Đăng nhập Docker Hub
docker login -u yourusername

# Tag images trước khi push
REGISTRY="yourdockerhubuser"
VERSION="1.0.0"
SERVICES=(auth-service catalog-service inventory-service cart-service order-service
  user-profile-service payment-service notification-service review-service
  voucher-service shipping-service search-service wishlist-service flash-sale-service
  analytics-service recommendation-service api-gateway eureka-server)

for svc in "${SERVICES[@]}"; do
  docker tag microservices/${svc}:latest ${REGISTRY}/${svc}:${VERSION}
  docker tag microservices/${svc}:latest ${REGISTRY}/${svc}:latest
  docker push ${REGISTRY}/${svc}:${VERSION}
  docker push ${REGISTRY}/${svc}:latest
done
```

### 4.3 Chạy Toàn Bộ Bằng Docker Compose

```bash
# Khởi động toàn bộ (bao gồm cả applications)
# Lưu ý: docker-compose.yml chứa services (không bao gồm API gateway và eureka)
docker compose up -d

# Khởi động chỉ infrastructure
docker compose up -d auth-db catalog-db inventory-db cart-db order-db \
  user-profile-db payment-db notification-db review-db voucher-db \
  shipping-db wishlist-db flash-sale-db analytics-db redis kafka elasticsearch pgadmin
```

### 4.4 Environment Variables Quan Trọng

Tạo file `.env` tại root của project:

```bash
# .env file
# ────────────────────────────────────────
# Database (mặc định dùng giá trị này cho development)
POSTGRES_USER=postgres
POSTGRES_PASSWORD=postgres

# Kafka
KAFKA_BOOTSTRAP_SERVERS=kafka:9092

# Redis
REDIS_HOST=redis
REDIS_PORT=6379

# AI Services (cho Review, Search, Recommendation)
AI_API_KEY=your-api-key-here
AI_BASE_URL=https://ark.ap-southeast.bytepluses.com/api/v3
AI_MODEL=kimi-k2.5

# Email (cho Notification Service)
MAIL_HOST=smtp.gmail.com
MAIL_USERNAME=your-email@gmail.com
MAIL_PASSWORD=your-app-password

# SonarQube (cho Jenkins/CI)
SONAR_DB_PASSWORD=sonarpassword
```

---

## 5. Hướng Dẫn Kubernetes Deployment

### 5.1 Cài Đặt Minikube (Local)

```bash
# Cài đặt Minikube và kubectl (nếu chưa cài)
brew install minikube kubectl   # macOS

# Khởi động Minikube với đủ tài nguyên
minikube start --cpus 4 --memory 8192 --disk-size 50g

# Kiểm tra trạng thái
minikube status
# Kết quả mong đợi:
# minikube: Running
# cluster: Running
# kubectl: Correctly Configured

# Bật addons cần thiết
minikube addons enable ingress
minikube addons enable metrics-server
minikube addons enable dashboard

# Xem Kubernetes Dashboard
minikube dashboard
```

### 5.2 Cấu Trúc Thư Mục K8s

```
k8s/
├── namespace.yml              # Định nghĩa namespace "microservices"
├── deploy.sh                  # Script triển khai tự động
├── config/                    # ConfigMaps và Secrets
│   ├── configmap.yml          # Biến môi trường chung
│   └── secrets.yml            # Thông tin nhạy cảm (base64 encoded)
├── infra/                     # Infrastructure deployments
│   ├── redis.yml
│   ├── kafka.yml
│   └── elasticsearch.yml
├── services/                  # Application deployments
│   ├── eureka-server.yml
│   ├── api-gateway.yml
│   ├── auth-service.yml
│   ├── catalog-service.yml
│   ├── ... (các service khác)
│   └── ingress.yml            # Ingress rules
└── monitoring/                # Monitoring stack
    └── ...
```

### 5.3 Deploy Lên Kubernetes

```bash
# Di chuyển vào thư mục k8s
cd /path/to/microservices-platform/k8s

# Chạy script triển khai
chmod +x deploy.sh
./deploy.sh
```

#### Chi Tiết Script `deploy.sh`

Script thực hiện **7 bước** theo thứ tự:

```bash
# Bước 1: Tạo namespace "microservices"
kubectl apply -f namespace.yml
# Tạo namespace riêng biệt, tránh xung đột với các ứng dụng khác

# Bước 2: Apply ConfigMaps và Secrets
kubectl apply -f config/
# Nạp cấu hình: DB URLs, Kafka brokers, Redis host, API keys...

# Bước 3: Deploy infrastructure (Redis, Kafka, Elasticsearch)
kubectl apply -f infra/
# Khởi động các dependencies trước khi deploy applications

# Bước 4: Chờ Redis sẵn sàng (timeout 120 giây)
kubectl -n microservices wait --for=condition=ready pod -l app=redis --timeout=120s

# Bước 5: Deploy Eureka Server trước (service discovery)
kubectl apply -f services/eureka-server.yml
# Chờ 15 giây để Eureka hoàn toàn sẵn sàng

# Bước 6: Deploy tất cả business services
# Vòng lặp apply từng file yml trong services/ (trừ eureka và ingress)
for f in services/*.yml; do
    kubectl apply -f "$f"
done

# Bước 7: Apply Ingress rules (routing từ ngoài vào)
kubectl apply -f services/ingress.yml
```

#### Kiểm Tra Sau Khi Deploy

```bash
# Xem trạng thái tất cả pods
kubectl get pods -n microservices
# Kết quả mong đợi: tất cả STATUS = Running

# Xem chi tiết một pod
kubectl describe pod <pod-name> -n microservices

# Xem logs của service
kubectl logs -f deployment/auth-service -n microservices
kubectl logs -f deployment/api-gateway -n microservices

# Xem tất cả services
kubectl get services -n microservices

# Xem Horizontal Pod Autoscaler
kubectl get hpa -n microservices

# Kiểm tra Ingress
kubectl get ingress -n microservices
```

### 5.4 Truy Cập Services Qua Port Forward

```bash
# Port forward API Gateway (cổng chính)
kubectl -n microservices port-forward svc/api-gateway 8080:8080 &

# Port forward Eureka Dashboard
kubectl -n microservices port-forward svc/eureka-server 8761:8761 &

# Truy cập
open http://localhost:8080/swagger-ui.html
open http://localhost:8761
```

### 5.5 Scaling Services

#### Auto-scaling (HPA - Horizontal Pod Autoscaler)

HPA đã được cấu hình cho các services quan trọng. Khi CPU vượt ngưỡng định nghĩa, Kubernetes tự động scale:

```bash
# Xem cấu hình HPA hiện tại
kubectl get hpa -n microservices -o wide

# Mô tả chi tiết HPA của một service
kubectl describe hpa api-gateway -n microservices

# Theo dõi auto-scaling theo thời gian thực
kubectl get hpa -n microservices -w
```

#### Scale Thủ Công

```bash
# Scale API Gateway lên 3 replicas
kubectl scale deployment api-gateway --replicas=3 -n microservices

# Scale Auth Service lên 2 replicas
kubectl scale deployment auth-service --replicas=2 -n microservices

# Scale nhiều services cùng lúc
for svc in api-gateway auth-service catalog-service order-service; do
  kubectl scale deployment $svc --replicas=2 -n microservices
done

# Xem trạng thái scaling
kubectl rollout status deployment api-gateway -n microservices
```

#### Scale Down (Tiết Kiệm Tài Nguyên)

```bash
# Scale xuống 1 replica cho development
kubectl scale deployment --all --replicas=1 -n microservices
```

### 5.6 Update Image (Rolling Deploy)

```bash
# Update image của một service cụ thể
kubectl set image deployment/auth-service \
  auth-service=microservices/auth-service:1.1.0 \
  -n microservices --record

# Xem tiến trình rolling update
kubectl rollout status deployment/auth-service -n microservices

# Rollback nếu cần
kubectl rollout undo deployment/auth-service -n microservices

# Xem lịch sử rollout
kubectl rollout history deployment/auth-service -n microservices
```

---

## 6. Hướng Dẫn CI/CD

### 6.1 Jenkins Pipeline

#### Cài Đặt Jenkins

```bash
# Bước 1: Tạo network (nếu chưa có)
docker network create microservices-network

# Bước 2: Khởi động Jenkins + SonarQube + Docker Registry
cd jenkins
docker compose -f docker-compose-jenkins.yml up -d

# Kiểm tra trạng thái
docker compose -f docker-compose-jenkins.yml ps
```

#### Stack Jenkins Bao Gồm:

| Container | Port | Mô Tả |
|-----------|------|--------|
| `jenkins` | 8888 (Web), 50000 (JNLP) | Jenkins LTS với JDK 21 |
| `sonarqube` | 9000 | SonarQube Community Edition 10 |
| `sonar-db` | (nội bộ) | PostgreSQL cho SonarQube |
| `docker-registry` | 5000 | Local Docker Registry (tuỳ chọn) |

```bash
# Truy cập Jenkins UI
open http://localhost:8888

# Lấy mật khẩu khởi tạo (lần đầu)
docker exec jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

#### Cấu Hình Credentials Trong Jenkins

Vào **Manage Jenkins → Credentials → System → Global credentials → Add Credentials**:

```
Credential 1: Docker Hub
  Kind: Username with password
  ID: docker-hub
  Username: <Docker Hub username>
  Password: <Docker Hub access token>

Credential 2: Docker Hub Username (text)
  Kind: Secret text
  ID: docker-hub-username
  Secret: <Docker Hub username>

Credential 3: SonarQube Token
  Kind: Secret text
  ID: sonar-token
  Secret: <SonarQube user token>

Credential 4: Kubeconfig Staging
  Kind: Secret file
  ID: kubeconfig-staging
  File: <Upload kubeconfig file cho staging cluster>

Credential 5: Kubeconfig Production
  Kind: Secret file
  ID: kubeconfig-production
  File: <Upload kubeconfig file cho production cluster>
```

#### Giải Thích Các Stage Trong Jenkinsfile

```
┌─────────────────────────────────────────────────────────────────────────┐
│                     JENKINS PIPELINE FLOW                               │
│                                                                         │
│  Stage 1: Checkout                                                      │
│  ────────────────                                                       │
│  • Clone source code từ SCM                                             │
│  • Lấy git commit hash ngắn (7 ký tự)                                  │
│  • Tạo IMAGE_TAG = "<build-number>-<commit-hash>"                       │
│  Ví dụ: IMAGE_TAG = "42-a3f9b2c"                                       │
│                                                                         │
│  Stage 2: Build & Test (PARALLEL - 18 services đồng thời)              │
│  ────────────────────────────────────────────────────────               │
│  • Mỗi service chạy: mvn -pl <service> -am verify -T 1C -q             │
│  • Thu thập JUnit test results từ surefire-reports/                     │
│  • 18 stages chạy song song → tiết kiệm thời gian tối đa               │
│                                                                         │
│  Stage 3: SonarQube Analysis                                            │
│  ───────────────────────────                                            │
│  • Chạy phân tích code quality với SonarQube                           │
│  • projectKey: microservices-platform                                   │
│  • Đọc báo cáo Jacoco coverage từ target/site/jacoco/                  │
│                                                                         │
│  Stage 4: Quality Gate                                                  │
│  ─────────────────────                                                  │
│  • Chờ SonarQube Quality Gate kết quả (timeout 5 phút)                 │
│  • NẾU FAIL → dừng pipeline, không deploy                              │
│  • Yêu cầu: line coverage ≥ 60%                                        │
│                                                                         │
│  Stage 5: Build Docker Images (CHỈ main/develop branch)                │
│  ──────────────────────────────────────────────────────                 │
│  • Build 18 Docker images song song                                     │
│  • Tag với IMAGE_TAG và "latest"                                        │
│  • BUILD_ARG: BUILD_VERSION=${IMAGE_TAG}                                │
│                                                                         │
│  Stage 6: Push Docker Images (CHỈ main/develop branch)                 │
│  ──────────────────────────────────────────────────────                 │
│  • Login Docker Hub với credentials "docker-hub"                        │
│  • Push 18 images song song (IMAGE_TAG + latest)                        │
│  • Logout Docker Hub sau khi push xong                                  │
│                                                                         │
│  Stage 7: Deploy → Staging (CHỈ develop branch)                        │
│  ──────────────────────────────────────────────                         │
│  • apply k8s/namespace.yml                                              │
│  • apply k8s/config/, k8s/infra/, k8s/services/                        │
│  • kubectl set image cho 18 deployments                                 │
│  • kubectl rollout status --timeout=5m                                  │
│                                                                         │
│  Stage 8: Deploy → Production (CHỈ main branch)                        │
│  ──────────────────────────────────────────────                         │
│  • MANUAL APPROVAL: Chờ admin/release-manager phê duyệt               │
│  • Input form: "Deploy to PRODUCTION?" + DEPLOY_NOTE                   │
│  • Sau khi phê duyệt: apply và rollout tương tự staging                │
│  • timeout rollout: 10 phút (dài hơn staging)                          │
└─────────────────────────────────────────────────────────────────────────┘
```

#### Cấu Hình Pipeline Job

1. Vào **New Item → Pipeline**
2. Tên: `microservices-platform`
3. **Pipeline → Definition:** Pipeline script from SCM
4. **SCM:** Git
5. **Repository URL:** `<git-repo-url>`
6. **Script Path:** `Jenkinsfile`
7. **Triggers:** Bật "GitHub hook trigger for GITScm polling"

#### Post Actions (Thông Báo Tự Động)

Jenkins tự động gửi thông báo:
- **Slack** (#ci-cd channel): kết quả SUCCESS / FAILURE / UNSTABLE
- **Email** (devops-team@company.com): chỉ khi FAILURE
- **JaCoCo Coverage Report**: tự động publish, yêu cầu ≥ 60% line coverage

### 6.2 GitHub Actions

#### Tổng Quan 4 Workflows

```
┌──────────────────────────────────────────────────────────────────────┐
│                    GITHUB ACTIONS WORKFLOWS                          │
│                                                                      │
│  1. ci.yml           → Trigger: push/PR to main,develop             │
│     Build + Test (18 matrix jobs)                                   │
│     → Aggregate test results                                        │
│     → SonarQube scan + Quality Gate                                 │
│     → Docker build & push (chỉ khi push)                           │
│                                                                      │
│  2. cd-staging.yml   → Trigger: push to develop (auto)              │
│     Needs: ci.yml success                                           │
│     → kubectl apply staging namespace                               │
│     → Update image tags → rollout                                   │
│                                                                      │
│  3. cd-production.yml → Trigger: push to main                       │
│     Needs: ci.yml success                                           │
│     → Manual approval (GitHub Environment protection rule)          │
│     → kubectl apply production namespace                            │
│     → Update image tags → rollout                                   │
│                                                                      │
│  4. pr-check.yml     → Trigger: pull_request                        │
│     → Code format check                                             │
│     → Build validation (không push image)                           │
│     → Test coverage report                                          │
│     → Security scan (OWASP/Trivy)                                   │
└──────────────────────────────────────────────────────────────────────┘
```

#### Chi Tiết ci.yml

**Job 1: `build-and-test`** (Matrix Strategy - 18 jobs song song)

```yaml
# Mỗi service chạy trên runner ubuntu-latest riêng biệt
strategy:
  fail-fast: false  # Một service fail không dừng các service khác
  matrix:
    service: [auth-service, catalog-service, ...]

steps:
  - Checkout code
  - Setup JDK 21 (Temurin distribution, với Maven cache)
  - mvn -pl <service> -am verify -T 1C -q
  - Upload test results (giữ 7 ngày)
  - Upload Jacoco coverage report (giữ 7 ngày)
```

**Job 2: `aggregate-test-results`** (chạy sau khi tất cả matrix jobs xong)
- Download tất cả test artifacts
- Publish unified test summary trên GitHub PR

**Job 3: `sonarqube`** (chỉ khi là push event, không phải PR)
- Fetch full git history (cần cho SonarQube blame)
- Chạy SonarQube scan
- Đợi Quality Gate result

**Job 4: `docker-build`** (Matrix - 18 images song song)
- Chỉ chạy khi push to main/develop
- Dùng `docker/build-push-action` với BuildKit cache (GitHub Actions cache)
- Tự động tag: `sha-<short>`, `<branch>`, và `latest` (chỉ cho default branch)

#### Repository Secrets Cần Cấu Hình

Vào **GitHub Repository → Settings → Secrets and variables → Actions → New repository secret**:

| Secret | Giá Trị | Dùng Cho |
|--------|---------|---------|
| `DOCKER_HUB_USERNAME` | Docker Hub username | Đăng nhập push images |
| `DOCKER_HUB_TOKEN` | Docker Hub access token | Đăng nhập push images |
| `SONAR_TOKEN` | SonarQube user token | Phân tích code quality |
| `SONAR_HOST_URL` | URL SonarQube server | Phân tích code quality |
| `KUBECONFIG_STAGING` | Nội dung file kubeconfig (base64) | Deploy staging |
| `KUBECONFIG_PRODUCTION` | Nội dung file kubeconfig (base64) | Deploy production |
| `SLACK_WEBHOOK_URL` | Slack Incoming Webhook URL | Thông báo kết quả |

#### Tạo Docker Hub Access Token

1. Vào https://hub.docker.com → Account Settings → Security
2. **New Access Token** → Đặt tên: `github-actions-push`
3. Permissions: **Read, Write, Delete**
4. Copy token và thêm vào GitHub Secrets

#### Cấu Hình Environment Protection (Production Approval)

1. Vào **Settings → Environments → New environment**
2. Tên: `production`
3. **Required reviewers:** thêm username của team lead
4. **Deployment branches:** chỉ cho phép `main`

---

## 7. Hướng Dẫn Terraform (AWS)

### 7.1 Cài Đặt và Cấu Hình AWS

```bash
# Cài đặt (nếu chưa cài - xem mục 2.1)
brew install terraform awscli

# Cấu hình AWS credentials
aws configure
# AWS Access Key ID:     <nhập access key>
# AWS Secret Access Key: <nhập secret key>
# Default region name:   ap-southeast-1   (Singapore - gần Việt Nam nhất)
# Default output format: json

# Kiểm tra kết nối
aws sts get-caller-identity
# Output: AccountId, UserId, Arn
```

### 7.2 Cấu Trúc Thư Mục Terraform

```
terraform/
├── main.tf                      # Module calls: VPC, EKS, RDS, Redis, Kafka
├── variables.tf                 # Khai báo tất cả biến
├── outputs.tf                   # Export giá trị: endpoints, ARNs
├── modules/
│   ├── eks/                     # EKS cluster module
│   ├── rds/                     # RDS PostgreSQL module
│   ├── elasticache/             # Redis cluster module
│   └── msk/                     # Kafka cluster module
└── environments/
    ├── dev/
    │   └── terraform.tfvars     # Giá trị biến cho môi trường dev
    ├── staging/
    │   └── terraform.tfvars
    └── prod/
        └── terraform.tfvars
```

### 7.3 Provisioning Infrastructure

```bash
# Di chuyển vào thư mục terraform
cd terraform

# Bước 1: Khởi tạo Terraform (tải providers và modules)
terraform init

# Kết quả mong đợi:
# Initializing modules...
# Downloading terraform-aws-modules/vpc/aws 5.x.x
# Initializing the backend...
# Terraform has been successfully initialized!

# Bước 2: Xem trước những gì sẽ được tạo (không thay đổi gì)
terraform plan -var-file=environments/dev/terraform.tfvars

# Kết quả: liệt kê ~50-80 resources sẽ được tạo
# + resource "aws_vpc" "this" { ... }
# + resource "aws_eks_cluster" "this" { ... }
# + ...

# Bước 3: Áp dụng (tạo thật sự) - cần ~15-20 phút
terraform apply -var-file=environments/dev/terraform.tfvars

# Xác nhận bằng cách nhập: yes

# Bước 4: (Staging/Production)
terraform apply -var-file=environments/staging/terraform.tfvars
terraform apply -var-file=environments/prod/terraform.tfvars
```

#### Ví Dụ File `terraform.tfvars` Cho Dev

```hcl
# environments/dev/terraform.tfvars

project_name  = "microservices-platform"
environment   = "dev"
region        = "ap-southeast-1"

# VPC
vpc_cidr             = "10.0.0.0/16"
availability_zones   = ["ap-southeast-1a", "ap-southeast-1b", "ap-southeast-1c"]
private_subnet_cidrs = ["10.0.1.0/24", "10.0.2.0/24", "10.0.3.0/24"]
public_subnet_cidrs  = ["10.0.101.0/24", "10.0.102.0/24", "10.0.103.0/24"]

# EKS
cluster_version    = "1.29"
eks_instance_types = ["t3.medium"]
eks_min_nodes      = 2
eks_max_nodes      = 4
eks_desired_nodes  = 2
eks_disk_size      = 50

# RDS PostgreSQL
rds_engine_version        = "16.1"
rds_instance_class        = "db.t3.medium"
rds_allocated_storage     = 20
rds_max_allocated_storage = 100
rds_multi_az              = false    # Chỉ true cho production
rds_backup_retention_days = 7
rds_deletion_protection   = false   # Chỉ true cho production

# Redis
redis_engine_version = "7.0"
redis_node_type      = "cache.t3.micro"

# Kafka
kafka_version        = "3.6.0"
kafka_broker_count   = 2
kafka_instance_type  = "kafka.t3.small"
kafka_ebs_volume_size = 100

common_tags = {
  Project     = "microservices-platform"
  ManagedBy   = "Terraform"
  Environment = "dev"
  Team        = "backend"
}
```

### 7.4 Tài Nguyên AWS Được Tạo

```
┌───────────────────────────────────────────────────────────────────────┐
│                    AWS INFRASTRUCTURE OVERVIEW                        │
│                                                                       │
│  NETWORKING                                                           │
│  ──────────                                                           │
│  • VPC: 10.0.0.0/16 (ap-southeast-1)                                 │
│  • 3 Public Subnets:  10.0.101.x, 10.0.102.x, 10.0.103.x            │
│  • 3 Private Subnets: 10.0.1.x, 10.0.2.x, 10.0.3.x                  │
│  • 1 Internet Gateway (cho public subnets)                            │
│  • 1 NAT Gateway (dev) / 3 NAT Gateways (prod)                       │
│                                                                       │
│  EKS CLUSTER                                                          │
│  ────────────                                                         │
│  • Kubernetes 1.29                                                    │
│  • Node Group "general": 2-4 nodes t3.medium (50GB EBS)              │
│  • Auto-scaling dựa theo CPU/memory                                   │
│                                                                       │
│  RDS POSTGRESQL                                                       │
│  ─────────────                                                        │
│  • Engine: PostgreSQL 16.1                                            │
│  • Instance: db.t3.medium                                             │
│  • Storage: 20GB → auto-scale tới 100GB                              │
│  • 14 databases: auth_db, catalog_db, inventory_db, cart_db,         │
│    order_db, user_profile_db, payment_db, notification_db,           │
│    review_db, voucher_db, shipping_db, wishlist_db,                  │
│    flash_sale_db, analytics_db                                        │
│  • Multi-AZ: false (dev) / true (prod)                               │
│  • Backup retention: 7 ngày                                           │
│                                                                       │
│  ELASTICACHE REDIS                                                    │
│  ─────────────────                                                    │
│  • Redis 7.0                                                          │
│  • Node type: cache.t3.micro (dev) / cache.r6g.large (prod)          │
│  • 1 node group, 1 replica                                            │
│  • Port: 6379                                                         │
│                                                                       │
│  MSK KAFKA                                                            │
│  ──────────                                                           │
│  • Kafka 3.6.0                                                        │
│  • 2 brokers (kafka.t3.small)                                         │
│  • 100GB EBS mỗi broker                                               │
│  • Monitoring: DEFAULT level                                          │
└───────────────────────────────────────────────────────────────────────┘
```

### 7.5 Chi Phí Ước Tính (Khu Vực Singapore)

| Tài Nguyên | Dev/tháng | Staging/tháng | Production/tháng |
|-----------|-----------|---------------|------------------|
| EKS Cluster | ~$73 | ~$73 | ~$73 |
| EC2 Workers (t3.medium x2) | ~$60 | ~$120 | ~$240 (x4) |
| RDS PostgreSQL (db.t3.medium) | ~$55 | ~$55 | ~$220 (Multi-AZ) |
| ElastiCache (cache.t3.micro) | ~$12 | ~$25 | ~$100 (r6g.large) |
| MSK Kafka (kafka.t3.small x2) | ~$50 | ~$100 | ~$200 (m5.large x3) |
| NAT Gateway | ~$32 | ~$32 | ~$96 (x3) |
| Load Balancer | ~$18 | ~$18 | ~$18 |
| **TỔNG** | **~$300** | **~$423** | **~$947** |

> **Lưu ý:** Chi phí thực tế có thể khác do data transfer, storage IOPS, và các tài nguyên phụ. Dùng [AWS Pricing Calculator](https://calculator.aws) để ước tính chính xác.

### 7.6 Dọn Dẹp Infrastructure

```bash
# Xoá toàn bộ infrastructure (CẢNH BÁO: không thể hoàn tác!)
terraform destroy -var-file=environments/dev/terraform.tfvars

# Xác nhận bằng cách nhập: yes
```

---

## 8. Hướng Dẫn Monitoring & Observability

### 8.1 Khởi Động Stack Monitoring

```bash
# Khởi động toàn bộ monitoring stack
docker compose -f docker-compose-monitoring.yml up -d

# Kiểm tra trạng thái
docker compose -f docker-compose-monitoring.yml ps

# Xem logs
docker compose -f docker-compose-monitoring.yml logs -f prometheus
```

Stack monitoring bao gồm:

| Container | Port | Vai Trò |
|-----------|------|---------|
| `prometheus` | 9090 | Thu thập và lưu trữ metrics |
| `grafana` | 3000 | Dashboard visualization |
| `alertmanager` | 9093 | Xử lý và route alerts |
| `elasticsearch-logs` | 9201 | Lưu trữ logs (tách biệt với search ES) |
| `kibana` | 5601 | Xem và tìm kiếm logs |
| `filebeat` | - | Thu thập logs từ Docker containers |

### 8.2 Prometheus (Thu Thập Metrics)

**URL:** http://localhost:9090

```
┌──────────────────────────────────────────────────────────────────┐
│                   PROMETHEUS CONFIGURATION                       │
│                                                                  │
│  Scrape interval: 15 giây (tất cả targets)                       │
│  Evaluation interval: 15 giây (alert rules)                      │
│  Storage retention: 30 ngày                                      │
│                                                                  │
│  17 SCRAPE TARGETS (Spring Boot Actuator):                       │
│  ─────────────────────────────────────────                       │
│  • api-gateway         → host.docker.internal:8080               │
│  • auth-service        → host.docker.internal:8081               │
│  • catalog-service     → host.docker.internal:8083               │
│  • inventory-service   → host.docker.internal:8084               │
│  • cart-service        → host.docker.internal:8085               │
│  • order-service       → host.docker.internal:8086               │
│  • user-profile-service → host.docker.internal:8087              │
│  • payment-service     → host.docker.internal:8088               │
│  • notification-service → host.docker.internal:8089              │
│  • review-service      → host.docker.internal:8090               │
│  • voucher-service     → host.docker.internal:8091               │
│  • shipping-service    → host.docker.internal:8092               │
│  • search-service      → host.docker.internal:8093               │
│  • wishlist-service    → host.docker.internal:8094               │
│  • flash-sale-service  → host.docker.internal:8095               │
│  • analytics-service   → host.docker.internal:8096               │
│  • recommendation-service → host.docker.internal:8097            │
│                                                                  │
│  Metrics path: /actuator/prometheus                              │
└──────────────────────────────────────────────────────────────────┘
```

#### Truy Vấn Prometheus Hữu Ích

```promql
# Kiểm tra tất cả targets up/down
up

# Request rate của API Gateway (request/giây)
rate(http_server_requests_seconds_count{job="api-gateway"}[5m])

# Latency P95 của Auth Service
histogram_quantile(0.95, rate(http_server_requests_seconds_bucket{job="auth-service"}[5m]))

# JVM Heap sử dụng (MB)
jvm_memory_used_bytes{area="heap"} / 1024 / 1024

# Error rate
rate(http_server_requests_seconds_count{status=~"5.."}[5m])
/ rate(http_server_requests_seconds_count[5m])
```

#### Alert Rules Đã Cấu Hình

```
• ServiceDown:        Service không scrape được > 1 phút       → CRITICAL
• HighLatency:        P95 latency > 2 giây trong 5 phút        → WARNING
• HighErrorRate:      Error rate > 10% trong 5 phút            → CRITICAL
• HighCPU:            CPU usage > 80% trong 5 phút             → WARNING
• HighMemory:         Memory usage > 85% trong 5 phút          → WARNING
• KafkaLag:           Consumer group lag > 10000               → WARNING
```

#### Kiểm Tra Targets Trên Prometheus

```
1. Mở http://localhost:9090
2. Vào Status → Targets
3. Xem danh sách targets và trạng thái UP/DOWN
4. Nếu target DOWN: kiểm tra service đang chạy và port đúng
```

### 8.3 Grafana (Dashboards Visualization)

**URL:** http://localhost:3000
**Login:** `admin` / `admin123`

#### Dashboards Có Sẵn

**Dashboard 1: Microservices Overview**

```
Panels bao gồm:
├── Service Health Status (tất cả services - màu xanh/đỏ)
├── Total Requests Per Second (biểu đồ theo thời gian)
├── P95 Latency per Service (heatmap)
├── Error Rate per Service (%)
├── Active Connections
└── Top 5 Slowest Endpoints
```

**Dashboard 2: JVM Dashboard**

```
Panels bao gồm:
├── Heap Memory Used vs Available
├── Non-Heap Memory
├── Garbage Collection (G1GC) - pause time, frequency
├── Thread Count (active, peak, daemon)
├── CPU Usage per Service
└── Class Loading Statistics
```

#### Thêm Data Source (Nếu Chưa Tự Động)

1. **Configuration → Data Sources → Add data source**
2. Chọn **Prometheus**
3. URL: `http://prometheus:9090`
4. Nhấn **Save & Test**

#### Import Dashboard Từ Grafana.com

```bash
# Dashboard IDs hữu ích:
# 4701  - JVM Micrometer (Spring Boot)
# 11378 - Microservices Dashboard
# 7362  - Docker Monitoring
# 3662  - Prometheus 2.0 Overview

# Cách import:
# 1. Vào Dashboards → Import
# 2. Nhập ID và nhấn Load
# 3. Chọn Prometheus data source
# 4. Import
```

### 8.4 ELK Stack (Centralized Logging)

#### Kibana: http://localhost:5601

```bash
# Filebeat tự động thu thập logs từ tất cả Docker containers
# Logs được gửi vào Elasticsearch (port 9201)

# Thiết lập Index Pattern trong Kibana:
# 1. Vào Stack Management → Index Patterns → Create index pattern
# 2. Index pattern: filebeat-*
# 3. Time field: @timestamp
# 4. Create index pattern

# Xem logs trong Discover:
# 1. Vào Discover
# 2. Chọn index pattern: filebeat-*
# 3. Filter theo container: container.name: auth-service
# 4. Tìm lỗi: level: ERROR
```

#### Truy Vấn Kibana Hữu Ích

```
Lọc logs của một service:
  container.name: "auth-service"

Lọc chỉ lỗi:
  log.level: ERROR

Lọc theo khoảng thời gian + service:
  container.name: "order-service" AND @timestamp: [now-1h TO now]

Tìm exception:
  message: *Exception*

Tìm slow queries:
  message: *slow* AND container.name: *service*
```

### 8.5 Alertmanager

**URL:** http://localhost:9093

Cấu hình file `monitoring/alertmanager/alertmanager.yml`:

```yaml
global:
  # SMTP cho email alerts
  smtp_smarthost: 'smtp.gmail.com:587'
  smtp_from: 'alerts@yourcompany.com'
  smtp_auth_username: 'alerts@yourcompany.com'
  smtp_auth_password: 'your-app-password'

route:
  group_by: ['alertname', 'cluster']
  group_wait: 10s
  group_interval: 5m
  repeat_interval: 3h
  receiver: 'slack-notifications'
  routes:
    - match:
        severity: critical
      receiver: 'pagerduty'

receivers:
  - name: 'slack-notifications'
    slack_configs:
      - api_url: 'https://hooks.slack.com/services/YOUR/WEBHOOK/URL'
        channel: '#alerts'
        title: '{{ .GroupLabels.alertname }}'
        text: '{{ range .Alerts }}{{ .Annotations.description }}{{ end }}'

  - name: 'email-devops'
    email_configs:
      - to: 'devops-team@yourcompany.com'
        headers:
          Subject: 'Alert: {{ .GroupLabels.alertname }}'
```

```bash
# Reload cấu hình Alertmanager (không cần restart)
curl -X POST http://localhost:9093/-/reload

# Kiểm tra alerts đang active
curl http://localhost:9093/api/v2/alerts | python3 -m json.tool
```

---

## 9. Hướng Dẫn Load Testing

### 9.1 Cài Đặt k6

```bash
# Xem mục 2.1 để cài đặt k6

# Kiểm tra cài đặt
k6 version
# Kết quả: k6 v0.50.x (...)
```

### 9.2 Chạy Load Tests

```bash
# Di chuyển vào thư mục load-tests
cd load-tests

# Test 1: Full System Load Test (mặc định)
# Scenario: ramp-up từ 10 → 50 → 100 users trong 5.5 phút
k6 run full-system-load-test.js

# Test 2: Stress Test (tìm giới hạn hệ thống)
# Scenario: ramp-up lên 500 concurrent users
k6 run --env SCENARIO=stress full-system-load-test.js

# Test 3: Spike Test (đột biến tải)
# Scenario: bình thường 10 users, đột ngột lên 200 trong 30 giây
k6 run --env SCENARIO=spike full-system-load-test.js

# Test 4: Soak Test (độ bền dài hạn)
# Scenario: 50 users liên tục trong 30 phút
k6 run --env SCENARIO=soak full-system-load-test.js

# Test 5: gRPC Load Test
k6 run grpc-load-test.js

# Test với output chi tiết
k6 run --out json=results.json full-system-load-test.js
```

### 9.3 Giải Thích Các Scenarios

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        LOAD TEST SCENARIOS                              │
│                                                                         │
│  DEFAULT (Kịch bản mặc định):                                           │
│  ─────────────────────────────                                          │
│  0:00 → 1:00    : Ramp up  10 users   (warm-up)                        │
│  1:00 → 2:00    : Stable   10 users                                     │
│  2:00 → 3:00    : Ramp up  50 users                                     │
│  3:00 → 4:00    : Stable   50 users   (normal load)                     │
│  4:00 → 5:00    : Ramp up 100 users                                     │
│  5:00 → 5:30    : Stable  100 users   (peak load)                       │
│  5:30 → 5:30    : Ramp down 0 users                                     │
│  Tổng thời gian: ~5.5 phút                                              │
│                                                                         │
│  STRESS (Kiểm tra giới hạn):                                            │
│  ────────────────────────────                                           │
│  Tăng dần: 50 → 100 → 200 → 500 users                                  │
│  Mỗi bước duy trì 2 phút                                                │
│  Mục tiêu: tìm điểm hệ thống bắt đầu degraded/fail                     │
│                                                                         │
│  SPIKE (Kiểm tra đột biến):                                             │
│  ──────────────────────────                                             │
│  Baseline 10 users → đột ngột 200 users trong 30 giây                  │
│  → trở về 10 users                                                      │
│  Mục tiêu: kiểm tra khả năng phục hồi sau spike traffic                 │
│                                                                         │
│  SOAK (Kiểm tra độ bền):                                                │
│  ──────────────────────                                                 │
│  50 users liên tục trong 30 phút                                        │
│  Mục tiêu: phát hiện memory leaks, connection pool exhaustion           │
└─────────────────────────────────────────────────────────────────────────┘
```

### 9.4 Performance Thresholds

```javascript
// Thresholds được cấu hình trong test files:
thresholds: {
  // 95% request phải hoàn thành trong 2 giây
  'http_req_duration': ['p(95)<2000'],

  // Error rate phải dưới 10%
  'http_req_failed': ['rate<0.10'],

  // 99% request phải hoàn thành trong 5 giây
  'http_req_duration': ['p(99)<5000'],
}
```

### 9.5 Đọc Kết Quả Test

```bash
# Kết quả mẫu sau khi chạy k6:
#
# ✓ status was 200
# ✓ transaction time OK
#
# checks.........................: 98.52% ✓ 8950 ✗ 132
# data_received..................: 45 MB  138 kB/s
# data_sent......................: 2.5 MB 7.5 kB/s
# http_req_blocked...............: avg=1.2ms   min=900ns   med=2.1µs   max=312ms   p(90)=4.5µs   p(95)=9.1µs
# http_req_connecting............: avg=578µs   min=0s      med=0s      max=150ms   p(90)=0s      p(95)=0s
# http_req_duration..............: avg=243ms   min=12ms    med=184ms   max=2.1s    p(90)=512ms   p(95)=789ms ✓
# http_req_failed................: 1.47%  ✓ 132 ✗ 8950
# http_req_receiving.............: avg=84µs    min=18µs    med=52µs    max=12ms    p(90)=156µs   p(95)=223µs
# http_req_sending...............: avg=22µs    min=7µs     med=16µs    max=2.4ms   p(90)=40µs    p(95)=58µs
# http_req_tls_handshaking.......: avg=0s      min=0s      med=0s      max=0s      p(90)=0s      p(95)=0s
# http_req_waiting...............: avg=243ms   min=12ms    med=184ms   max=2.1s    p(90)=511ms   p(95)=789ms
# http_reqs......................: 9082   27.6/s
# iteration_duration.............: avg=1.24s   min=12ms    med=1.18s   max=4.5s    p(90)=2.1s    p(95)=2.5s
# iterations.....................: 2270   6.9/s
# vus............................: 10     min=10      max=100
# vus_max........................: 100    min=100     max=100

# Giải thích kết quả:
# - p(95) = 789ms → PASS (dưới 2000ms)
# - error rate = 1.47% → PASS (dưới 10%)
# - throughput = 27.6 req/s
```

---

## 10. Bảng Port Mapping Đầy Đủ

### 10.1 Application Services

| Service | REST Port | gRPC Port | Database Port | Database |
|---------|-----------|-----------|---------------|----------|
| API Gateway | **8080** | - | - | - |
| Eureka Server | **8761** | - | - | - |
| Auth Service | **8081** | **9091** | 5432 | auth\_db |
| Catalog Service | **8083** | - | 5434 | catalog\_db |
| Inventory Service | **8084** | **9084** | 5438 | inventory\_db |
| Cart Service | **8085** | **9085** | 5439 | cart\_db |
| Order Service | **8086** | - | 5440 | order\_db |
| User Profile Service | **8087** | - | 5435 | user\_profile\_db |
| Payment Service | **8088** | - | 5436 | payment\_db |
| Notification Service | **8089** | - | 5437 | notification\_db |
| Review Service | **8090** | - | 5441 | review\_db |
| Voucher Service | **8091** | - | 5442 | voucher\_db |
| Shipping Service | **8092** | - | 5443 | shipping\_db |
| Search Service | **8093** | - | - | Elasticsearch |
| Wishlist Service | **8094** | - | 5444 | wishlist\_db |
| Flash Sale Service | **8095** | - | 5445 | flash\_sale\_db |
| Analytics Service | **8096** | - | 5446 | analytics\_db |
| Recommendation Service | **8097** | - | - | (in-memory + Kafka) |

### 10.2 Infrastructure

| Component | Port | Giao Thức | Ghi Chú |
|-----------|------|-----------|---------|
| Redis | **6379** | Redis protocol | Cache, session, rate-limiting |
| Apache Kafka | **9092** | Kafka protocol | Broker (KRaft mode) |
| Kafka Controller | 9093 | Internal | Nội bộ Kafka cluster |
| Elasticsearch | **9200** | HTTP | Search & analytics |
| pgAdmin | **5050** | HTTP | Database management UI |

### 10.3 Monitoring Stack

| Component | Port | Giao Thức | URL |
|-----------|------|-----------|-----|
| Prometheus | **9090** | HTTP | http://localhost:9090 |
| Grafana | **3000** | HTTP | http://localhost:3000 |
| Alertmanager | **9093** | HTTP | http://localhost:9093 |
| Kibana | **5601** | HTTP | http://localhost:5601 |
| Elasticsearch (logs) | 9201 | HTTP | http://localhost:9201 |

### 10.4 CI/CD Tools

| Component | Port | Giao Thức | URL |
|-----------|------|-----------|-----|
| Jenkins | **8888** | HTTP | http://localhost:8888 |
| Jenkins Agent (JNLP) | 50000 | TCP | (nội bộ) |
| SonarQube | **9000** | HTTP | http://localhost:9000 |
| Docker Registry | 5000 | HTTP | http://localhost:5000 |

---

## 11. Tài Khoản Mặc Định

> **Cảnh báo bảo mật:** Thay đổi tất cả mật khẩu mặc định trước khi triển khai lên môi trường staging/production!

### 11.1 Tài Khoản Ứng Dụng

| Role | Username | Password | Endpoint |
|------|----------|----------|---------|
| Admin (toàn quyền) | `admin` | `admin123` | POST /api/auth/login |
| Manager (quản lý) | `manager` | `manager123` | POST /api/auth/login |
| User (người dùng) | `user` | `user123` | POST /api/auth/login |

```bash
# Ví dụ lấy JWT token
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['token'])")

# Dùng token để gọi API
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/products
```

### 11.2 Tài Khoản Công Cụ

| Hệ Thống | Username | Password | URL |
|----------|----------|----------|-----|
| pgAdmin | `admin@admin.com` | `admin` | http://localhost:5050 |
| Grafana | `admin` | `admin123` | http://localhost:3000 |
| Jenkins | `admin` | *(xem setup wizard)* | http://localhost:8888 |
| SonarQube | `admin` | `admin` | http://localhost:9000 |

### 11.3 Tài Khoản Database

| Database | Host | Port | Username | Password |
|----------|------|------|----------|----------|
| auth\_db | localhost | 5432 | postgres | postgres |
| catalog\_db | localhost | 5434 | postgres | postgres |
| inventory\_db | localhost | 5438 | postgres | postgres |
| cart\_db | localhost | 5439 | postgres | postgres |
| order\_db | localhost | 5440 | postgres | postgres |
| (tất cả 14 databases) | localhost | 543x | postgres | postgres |

```bash
# Kết nối đến một database
psql -h localhost -p 5432 -U postgres -d auth_db

# Thông qua Docker
docker exec -it auth-db psql -U postgres -d auth_db
```

---

## 12. Troubleshooting

### 12.1 Port Đã Bị Chiếm Dụng

**Triệu chứng:**
```
Error response from daemon: driver failed programming external connectivity:
Bind for 0.0.0.0:5432 failed: port is already allocated
```

**Cách xử lý:**

```bash
# Tìm process đang dùng port (macOS/Linux)
lsof -i :5432
# Hoặc
sudo netstat -tulpn | grep 5432

# Kill process (thay <PID> bằng số thực)
kill -9 <PID>

# Hoặc dừng service hệ thống (ví dụ PostgreSQL local)
# macOS
brew services stop postgresql@15
# Ubuntu
sudo systemctl stop postgresql

# Sau đó khởi động lại Docker
docker compose up -d
```

### 12.2 Out of Memory (OOM)

**Triệu chứng:**
```
Container killed. OOMKilled: true
java.lang.OutOfMemoryError: Java heap space
```

**Cách xử lý:**

```bash
# Kiểm tra memory đang dùng
docker stats --no-stream

# Xem container bị OOM kill
docker inspect <container-id> | grep OOMKilled

# Giải pháp 1: Tăng RAM cho Docker Desktop
# Docker Desktop → Settings → Resources → Memory → Tăng lên 16GB

# Giải pháp 2: Giảm heap size JVM
# Trong docker-compose.yml, thêm environment:
# JAVA_OPTS: "-Xms128m -Xmx512m"

# Giải pháp 3: Chỉ chạy services cần thiết
docker compose up -d auth-db catalog-db redis kafka elasticsearch
# Chạy riêng service đang develop
cd auth-service && mvn spring-boot:run

# Giải pháp 4: Dừng containers không dùng
docker compose stop analytics-service recommendation-service search-service
```

### 12.3 Database Connection Refused

**Triệu chứng:**
```
Connection refused: localhost/127.0.0.1:5432
Unable to acquire JDBC Connection
HikariPool-1 - Connection is not available, request timed out
```

**Cách xử lý:**

```bash
# Bước 1: Kiểm tra container database đang chạy
docker ps | grep auth-db

# Bước 2: Kiểm tra health check
docker inspect auth-db | grep -A 10 '"Health"'
# Nếu Status: "starting" → đang khởi động, chờ thêm
# Nếu Status: "unhealthy" → có vấn đề

# Bước 3: Xem logs database
docker logs auth-db --tail=50

# Bước 4: Test kết nối trực tiếp
docker exec auth-db pg_isready -U postgres

# Bước 5: Nếu database chưa được khởi tạo
docker exec auth-db psql -U postgres -c "\l"
# Nếu database không tồn tại:
docker exec auth-db psql -U postgres -c "CREATE DATABASE auth_db;"

# Bước 6: Kiểm tra service kết nối đúng host
# Trong docker-compose.yml: DB_URL=jdbc:postgresql://auth-db:5432/auth_db (đúng)
# Khi chạy local JVM: DB_URL=jdbc:postgresql://localhost:5432/auth_db

# Bước 7: Restart container database
docker compose restart auth-db
# Chờ 30 giây rồi thử lại
```

### 12.4 Kafka Broker Not Available

**Triệu chứng:**
```
org.apache.kafka.common.errors.TimeoutException: Topic not found after 60000 ms
WARN  NetworkClient - [Consumer] Connection to node -1 could not be established. Broker may not be available.
```

**Cách xử lý:**

```bash
# Bước 1: Kiểm tra Kafka container
docker ps | grep kafka
docker logs kafka --tail=100

# Bước 2: Kiểm tra Kafka có thể list topics
docker exec kafka /opt/kafka/bin/kafka-topics.sh \
  --bootstrap-server localhost:9092 --list

# Nếu lệnh trên fail, Kafka chưa sẵn sàng → chờ thêm

# Bước 3: Tạo topic thủ công nếu cần
docker exec kafka /opt/kafka/bin/kafka-topics.sh \
  --bootstrap-server localhost:9092 \
  --create --topic order-events \
  --partitions 3 --replication-factor 1

# Bước 4: Test produce/consume
# Produce
docker exec -it kafka /opt/kafka/bin/kafka-console-producer.sh \
  --bootstrap-server localhost:9092 --topic test-topic

# Consume (terminal khác)
docker exec -it kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic test-topic --from-beginning

# Bước 5: Kiểm tra advertised listeners
# Trong docker-compose.yml, đảm bảo:
# KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:9092
# (Services trong Docker network dùng hostname "kafka")
# (JVM chạy local dùng PLAINTEXT://localhost:9092)

# Bước 6: Restart Kafka
docker compose restart kafka
```

### 12.5 Elasticsearch Cluster Health Yellow/Red

**Triệu chứng:**
```
{"status": "red", "timed_out": false}
ClusterBlockException: blocked by: [SERVICE_UNAVAILABLE/1/state not recovered / initialized]
```

**Cách xử lý:**

```bash
# Bước 1: Kiểm tra cluster health
curl -s http://localhost:9200/_cluster/health | python3 -m json.tool

# Giải thích status:
# "green"  → Tất cả primary + replica shards OK
# "yellow" → Tất cả primary shards OK, một số replica thiếu (thường do single-node)
# "red"    → Một số primary shards không available → MẤT DỮ LIỆU

# Bước 2: Nếu "yellow" (thường gặp trong dev - single node)
# Đây là BÌNH THƯỜNG khi chạy single-node
# Vì không có node thứ 2 để allocate replicas

# Bước 3: Tắt replica để hết yellow (single-node dev)
curl -X PUT http://localhost:9200/_settings \
  -H "Content-Type: application/json" \
  -d '{"index": {"number_of_replicas": 0}}'

# Bước 4: Xem logs
docker logs elasticsearch --tail=100

# Bước 5: Kiểm tra disk space (ES tự lock nếu disk > 85%)
df -h /var/lib/docker
# Nếu đầy: dọn dẹp Docker images/volumes
docker system prune -a

# Bước 6: Kiểm tra heap settings
# Trong docker-compose.yml:
# ES_JAVA_OPTS: "-Xms512m -Xmx512m"
# Tăng lên "-Xms1g -Xmx1g" nếu có RAM

# Bước 7: Restart Elasticsearch
docker compose restart elasticsearch
```

### 12.6 Eureka Service Not Registering

**Triệu chứng:**
```
com.netflix.discovery.shared.transport.TransportException:
Cannot execute request on any known server
```

**Cách xử lý:**

```bash
# Bước 1: Đảm bảo Eureka server đang chạy trước
curl http://localhost:8761/actuator/health

# Bước 2: Kiểm tra cấu hình trong application.yml của mỗi service
# eureka:
#   client:
#     service-url:
#       defaultZone: http://localhost:8761/eureka/  # Chạy local
#       # HOẶC (chạy trong Docker):
#       defaultZone: http://eureka-server:8761/eureka/

# Bước 3: Kiểm tra logs service
# Tìm: "Registering application ... with eureka"
# Nếu thấy "Cannot communicate with Eureka server" → sai URL

# Bước 4: Mở Eureka dashboard
open http://localhost:8761
# Kiểm tra "Instances currently registered with Eureka"
```

### 12.7 Jenkins Pipeline Fails

**Triệu chứng:** Stage Build & Test đỏ

```bash
# Xem logs của stage trong Jenkins UI
# Hoặc chạy local để debug:

# Test một service cụ thể
mvn -pl auth-service -am verify -T 1C

# Xem test failures
cat auth-service/target/surefire-reports/*.txt

# SonarQube Quality Gate fails
# → Xem báo cáo trên SonarQube: http://localhost:9000
# → Project: microservices-platform
# → Tăng test coverage bằng cách thêm unit tests

# Docker build fails
# → Kiểm tra JAVA_HOME đúng version 21
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
# → Kiểm tra Maven build thành công trước
mvn package -DskipTests -pl auth-service
```

---

## 13. Cấu Trúc Thư Mục Dự Án

```
microservices-platform/
│
├── 📁 api-gateway/                     # API Gateway (Spring Cloud Gateway)
│   ├── src/main/java/
│   ├── src/main/resources/
│   │   └── application.yml             # Route config, rate limiting
│   ├── Dockerfile
│   └── pom.xml
│
├── 📁 auth-service/                    # Authentication & Authorization
│   ├── src/main/java/
│   ├── src/main/resources/
│   ├── Dockerfile
│   └── pom.xml
│
├── 📁 catalog-service/                 # Product & Category management
├── 📁 inventory-service/               # Stock management (gRPC server)
├── 📁 cart-service/                    # Shopping cart (gRPC client)
├── 📁 order-service/                   # Order management
├── 📁 user-profile-service/            # User profiles
├── 📁 payment-service/                 # Payment processing
├── 📁 notification-service/            # Email & push notifications
├── 📁 review-service/                  # Product reviews (AI moderation)
├── 📁 voucher-service/                 # Discount vouchers
├── 📁 shipping-service/                # Shipping management
├── 📁 search-service/                  # Full-text search (Elasticsearch + AI)
├── 📁 wishlist-service/                # User wishlists
├── 📁 flash-sale-service/              # Flash sales & countdown
├── 📁 analytics-service/               # Analytics & reporting
├── 📁 recommendation-service/          # AI-powered recommendations
├── 📁 eureka-server/                   # Service Discovery
│
├── 📁 common-lib/                      # Shared library (DTOs, utils, proto)
│   ├── src/main/java/
│   │   └── com/microservices/common/
│   │       ├── dto/                    # Shared Data Transfer Objects
│   │       ├── exception/             # Common exceptions
│   │       └── util/                  # Shared utilities
│   └── pom.xml
│
├── 📁 k8s/                             # Kubernetes manifests
│   ├── namespace.yml
│   ├── deploy.sh                       # Deployment script
│   ├── config/                         # ConfigMaps & Secrets
│   ├── infra/                          # Redis, Kafka, ES deployments
│   ├── services/                       # App service deployments + Ingress
│   └── monitoring/                     # Prometheus, Grafana K8s configs
│
├── 📁 terraform/                       # Infrastructure as Code (AWS)
│   ├── main.tf                         # VPC, EKS, RDS, Redis, Kafka
│   ├── variables.tf                    # Variable declarations
│   ├── outputs.tf                      # Output values (endpoints, ARNs)
│   ├── modules/
│   │   ├── eks/                        # EKS cluster module
│   │   ├── rds/                        # RDS PostgreSQL module
│   │   ├── elasticache/                # Redis module
│   │   └── msk/                        # Kafka module
│   └── environments/
│       ├── dev/terraform.tfvars
│       ├── staging/terraform.tfvars
│       └── prod/terraform.tfvars
│
├── 📁 monitoring/                      # Monitoring configurations
│   ├── prometheus/
│   │   ├── prometheus.yml              # Scrape configs (17 targets)
│   │   └── alert-rules.yml            # Alert definitions
│   ├── grafana/
│   │   ├── provisioning/              # Auto-provision datasources
│   │   └── dashboards/                # Dashboard JSON files
│   ├── alertmanager/
│   │   └── alertmanager.yml           # Alert routing & receivers
│   └── filebeat/
│       └── filebeat.yml               # Log shipping config
│
├── 📁 jenkins/                         # Jenkins CI/CD setup
│   ├── docker-compose-jenkins.yml      # Jenkins + SonarQube + Registry
│   ├── plugins.txt                     # Jenkins plugins list
│   └── casc.yml                        # Jenkins Configuration as Code
│
├── 📁 load-tests/                      # k6 Load tests
│   ├── full-system-load-test.js        # Full system load test
│   └── grpc-load-test.js              # gRPC specific load test
│
├── 📁 .github/                         # GitHub Actions
│   └── workflows/
│       ├── ci.yml                      # Build + Test + Sonar + Docker
│       ├── cd-staging.yml             # Auto deploy to staging
│       ├── cd-production.yml          # Manual approve → production
│       └── pr-check.yml               # PR validation
│
├── 📄 docker-compose.yml               # Main infrastructure + some services
├── 📄 docker-compose-monitoring.yml    # Monitoring stack
├── 📄 Jenkinsfile                      # Jenkins Pipeline definition
├── 📄 build-images.sh                  # Build all Docker images script
├── 📄 start.sh                         # Start all services script
├── 📄 stop.sh                          # Stop all services script
├── 📄 pom.xml                          # Root Maven POM (parent)
├── 📄 GATEWAY_GUIDE.md                 # API Gateway documentation
└── 📁 docs/                            # Project documentation
    └── deployment-guide.md             # (file này)
```

---

## Phụ Lục

### A. Quick Start Checklist

```
Trước khi bắt đầu:
  ☐ Java 21 đã cài: java -version
  ☐ Maven 3.9+ đã cài: mvn -version
  ☐ Docker đã cài và chạy: docker info
  ☐ RAM >= 16GB: (kiểm tra Activity Monitor / htop)
  ☐ Disk space >= 20GB: df -h

Development setup:
  ☐ Clone repository
  ☐ docker compose up -d  (khởi động infrastructure)
  ☐ Tất cả containers healthy: docker compose ps
  ☐ export JAVA_HOME=$(/usr/libexec/java_home -v 21)
  ☐ mvn clean install -DskipTests
  ☐ Khởi động Eureka: cd eureka-server && mvn spring-boot:run
  ☐ Khởi động Auth: cd auth-service && mvn spring-boot:run
  ☐ Khởi động các services còn lại
  ☐ Kiểm tra Eureka dashboard: http://localhost:8761
  ☐ Test API qua Swagger: http://localhost:8080/swagger-ui.html
```

### B. Lệnh Docker Compose Hữu Ích

```bash
# Xem logs real-time của tất cả services
docker compose logs -f

# Xem logs của một service
docker compose logs -f auth-service

# Khởi động lại một service
docker compose restart order-service

# Rebuild và khởi động
docker compose up -d --build catalog-service

# Dừng và xoá containers + volumes (CẢNH BÁO: xoá dữ liệu!)
docker compose down -v

# Dọn dẹp images, containers không dùng
docker system prune -f
docker volume prune -f
```

### C. Lệnh Kubernetes Hữu Ích

```bash
# Xem tất cả resources trong namespace
kubectl get all -n microservices

# Xem events (debug lỗi)
kubectl get events -n microservices --sort-by='.lastTimestamp'

# Exec vào container
kubectl exec -it deployment/auth-service -n microservices -- /bin/sh

# Copy file từ pod ra local
kubectl cp microservices/auth-service-pod:/app/logs/app.log ./app.log

# Xem resource usage (cần metrics-server)
kubectl top pods -n microservices
kubectl top nodes
```

### D. Liên Hệ Và Hỗ Trợ

Nếu gặp vấn đề không có trong tài liệu này:

1. Kiểm tra **GitHub Issues** của repository
2. Xem **logs chi tiết** bằng lệnh `docker logs <container> --tail=200`
3. Kiểm tra **Prometheus targets** tại http://localhost:9090/targets
4. Xem **Kibana logs** tại http://localhost:5601

---

*Tài liệu này được cập nhật theo phiên bản mã nguồn. Mọi thay đổi về cấu hình hoặc cấu trúc dự án cần được phản ánh vào tài liệu này.*
