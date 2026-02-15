#!/bin/bash

# =============================================================================
# Microservices Platform - Startup Script
# =============================================================================
# Usage:
#   ./start.sh              - Start all services
#   ./start.sh db           - Start only databases (Docker)
#   ./start.sh auth         - Start auth-service only
#   ./start.sh category     - Start category-service only
#   ./start.sh product      - Start product-service only
#   ./start.sh gateway      - Start api-gateway only
#   ./start.sh eureka       - Start eureka-server only
#   ./start.sh stop         - Stop all Docker containers
#   ./start.sh clean        - Stop containers and remove volumes
# =============================================================================

set -e

# Java 21 for Lombok compatibility
export JAVA_HOME=/opt/homebrew/Cellar/openjdk@21/21.0.9/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

# Project root directory
PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"

# Functions
print_header() {
    echo -e "${BLUE}=============================================${NC}"
    echo -e "${BLUE}$1${NC}"
    echo -e "${BLUE}=============================================${NC}"
}

print_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

print_warning() {
    echo -e "${YELLOW}⚠ $1${NC}"
}

print_error() {
    echo -e "${RED}✗ $1${NC}"
}

check_docker() {
    if ! command -v docker &> /dev/null; then
        print_error "Docker is not installed"
        exit 1
    fi
    if ! docker info &> /dev/null; then
        print_error "Docker is not running"
        exit 1
    fi
    print_success "Docker is running"
}

check_java() {
    if ! command -v java &> /dev/null; then
        print_error "Java is not installed"
        exit 1
    fi
    JAVA_VERSION=$(java -version 2>&1 | head -n 1 | cut -d'"' -f2 | cut -d'.' -f1)
    print_success "Java $JAVA_VERSION detected"
}

check_maven() {
    if ! command -v mvn &> /dev/null; then
        print_error "Maven is not installed"
        exit 1
    fi
    print_success "Maven detected"
}

start_databases() {
    print_header "Starting Databases (Docker)"
    cd "$PROJECT_DIR"

    docker-compose up -d auth-db product-db category-db redis pgadmin

    echo "Waiting for databases to be ready..."
    sleep 5

    # Check PostgreSQL containers
    for db in auth-db product-db category-db; do
        if docker ps | grep -q $db; then
            print_success "$db is running"
        else
            print_warning "$db may not be running"
        fi
    done

    # Check Redis
    if docker ps | grep -q redis; then
        print_success "Redis is running"
    fi

    echo ""
    echo "Database ports:"
    echo "  - auth-db:      localhost:5432"
    echo "  - product-db:   localhost:5434"
    echo "  - category-db:  localhost:5435"
    echo "  - redis:        localhost:6379"
    echo "  - pgadmin:      localhost:5050 (admin@admin.com / admin)"
}

start_pgadmin() {
    print_header "Starting PgAdmin"
    cd "$PROJECT_DIR"
    docker-compose up -d pgadmin
    print_success "PgAdmin available at http://localhost:5050"
}

build_project() {
    print_header "Building Project"
    cd "$PROJECT_DIR"

    # Install parent pom
    mvn install -N -DskipTests -q
    print_success "Parent POM installed"

    # Build common-lib first
    cd "$PROJECT_DIR/common-lib"
    mvn clean install -DskipTests -q
    print_success "common-lib built"

    cd "$PROJECT_DIR"
}

start_eureka() {
    print_header "Starting Eureka Server (Port 8761)"
    cd "$PROJECT_DIR/eureka-server"
    mvn spring-boot:run -DskipTests &
    sleep 10
    print_success "Eureka Server starting at http://localhost:8761"
}

start_auth_service() {
    print_header "Starting Auth Service (Port 8081)"
    cd "$PROJECT_DIR/auth-service"
    mvn spring-boot:run -DskipTests &
    sleep 5
    print_success "Auth Service starting at http://localhost:8081"
    echo "  - Swagger: http://localhost:8081/swagger-ui.html"
}

start_category_service() {
    print_header "Starting Category Service (Port 8082, gRPC 9082)"
    cd "$PROJECT_DIR/category-service"
    mvn spring-boot:run -DskipTests &
    sleep 5
    print_success "Category Service starting at http://localhost:8082"
    echo "  - Swagger: http://localhost:8082/swagger-ui.html"
    echo "  - gRPC:    localhost:9082"
}

start_product_service() {
    print_header "Starting Product Service (Port 8083)"
    cd "$PROJECT_DIR/product-service"
    mvn spring-boot:run -DskipTests &
    sleep 5
    print_success "Product Service starting at http://localhost:8083"
    echo "  - Swagger: http://localhost:8083/swagger-ui.html"
}

start_gateway() {
    print_header "Starting API Gateway (Port 8080)"
    cd "$PROJECT_DIR/api-gateway"
    mvn spring-boot:run -DskipTests &
    sleep 5
    print_success "API Gateway starting at http://localhost:8080"
}

stop_all() {
    print_header "Stopping All Services"

    # Stop Java processes
    pkill -f "spring-boot:run" 2>/dev/null || true
    pkill -f "auth-service" 2>/dev/null || true
    pkill -f "category-service" 2>/dev/null || true
    pkill -f "product-service" 2>/dev/null || true
    pkill -f "api-gateway" 2>/dev/null || true
    pkill -f "eureka-server" 2>/dev/null || true
    print_success "Java services stopped"

    # Stop Docker containers
    cd "$PROJECT_DIR"
    docker-compose down
    print_success "Docker containers stopped"
}

clean_all() {
    print_header "Cleaning All (Stop + Remove Volumes)"
    stop_all
    cd "$PROJECT_DIR"
    docker-compose down -v
    print_success "Volumes removed"
}

show_status() {
    print_header "Service Status"

    echo "Docker containers:"
    docker-compose ps 2>/dev/null || echo "  No containers running"

    echo ""
    echo "Java processes:"
    ps aux | grep -E "(spring-boot|auth-service|category-service|product-service|api-gateway|eureka)" | grep -v grep || echo "  No Java services running"
}

show_logs() {
    SERVICE=$1
    if [ -z "$SERVICE" ]; then
        docker-compose logs -f
    else
        docker-compose logs -f $SERVICE
    fi
}

# Main script
case "${1:-all}" in
    db|database)
        check_docker
        start_databases
        ;;
    auth)
        check_java
        check_maven
        start_auth_service
        ;;
    category)
        check_java
        check_maven
        start_category_service
        ;;
    product)
        check_java
        check_maven
        start_product_service
        ;;
    gateway)
        check_java
        check_maven
        start_gateway
        ;;
    eureka)
        check_java
        check_maven
        start_eureka
        ;;
    build)
        check_java
        check_maven
        build_project
        ;;
    stop)
        stop_all
        ;;
    clean)
        clean_all
        ;;
    status)
        show_status
        ;;
    logs)
        show_logs $2
        ;;
    all)
        print_header "Starting Microservices Platform"
        check_docker
        check_java
        check_maven

        # Build first
        build_project

        # Start databases
        start_databases

        echo ""
        print_warning "Press Enter to start Java services, or Ctrl+C to exit..."
        read

        # Start services in order
        start_eureka
        sleep 10

        start_auth_service
        sleep 5

        start_category_service
        sleep 5

        start_product_service
        sleep 5

        start_gateway

        echo ""
        print_header "All Services Started"
        echo ""
        echo "Endpoints:"
        echo "  - API Gateway:        http://localhost:8080/swagger-ui.html"
        echo "  - Auth Service:       http://localhost:8081/swagger-ui.html"
        echo "  - Category Service:   http://localhost:8082/swagger-ui.html"
        echo "  - Product Service:    http://localhost:8083/swagger-ui.html"
        echo "  - PgAdmin:            http://localhost:5050"
        echo ""
        echo "gRPC Ports:"
        echo "  - Category gRPC:      localhost:9082"
        echo ""
        echo "To stop all services: ./start.sh stop"
        ;;
    *)
        echo "Usage: $0 {all|db|auth|category|product|gateway|eureka|build|stop|clean|status|logs}"
        echo ""
        echo "Commands:"
        echo "  all       - Start all services (default)"
        echo "  db        - Start only databases (Docker)"
        echo "  auth      - Start auth-service only"
        echo "  category  - Start category-service only"
        echo "  product   - Start product-service only"
        echo "  gateway   - Start api-gateway only"
        echo "  eureka    - Start eureka-server only"
        echo "  build     - Build all modules"
        echo "  stop      - Stop all services"
        echo "  clean     - Stop and remove Docker volumes"
        echo "  status    - Show service status"
        echo "  logs      - Show Docker logs (optional: service name)"
        exit 1
        ;;
esac
