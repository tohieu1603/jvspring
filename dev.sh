#!/bin/bash

# =============================================================================
# Quick Dev Script - Start databases + available services
# =============================================================================

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
LOG_DIR="$PROJECT_DIR/logs"

# Java 21 for Lombok compatibility
export JAVA_HOME=/opt/homebrew/Cellar/openjdk@21/21.0.9/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"

# Colors
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
RED='\033[0;31m'
NC='\033[0m'

mkdir -p "$LOG_DIR"

echo -e "${BLUE}=== Starting Microservices Platform ===${NC}"
echo -e "${YELLOW}Using Java: $(java -version 2>&1 | head -n1)${NC}"

# 1. Start databases
echo -e "${YELLOW}Starting databases...${NC}"
docker-compose up -d auth-db category-db product-db redis pgadmin
sleep 3
echo -e "${GREEN}✓ Databases started${NC}"

# 2. Build common-lib
echo -e "${YELLOW}Building common-lib...${NC}"
cd "$PROJECT_DIR"
mvn install -N -DskipTests -q 2>/dev/null
cd "$PROJECT_DIR/common-lib"
mvn install -DskipTests -q 2>/dev/null
echo -e "${GREEN}✓ common-lib built${NC}"

# 3. Start Auth Service (8081)
echo -e "${YELLOW}Starting Auth Service (port 8081)...${NC}"
cd "$PROJECT_DIR/auth-service"
mvn spring-boot:run -DskipTests > "$LOG_DIR/auth-service.log" 2>&1 &
echo $! > "$LOG_DIR/auth-service.pid"
sleep 8

# 4. Start Category Service (8082, gRPC 9082)
echo -e "${YELLOW}Starting Category Service (port 8082, gRPC 9082)...${NC}"
cd "$PROJECT_DIR/category-service"
mvn spring-boot:run -DskipTests > "$LOG_DIR/category-service.log" 2>&1 &
echo $! > "$LOG_DIR/category-service.pid"
sleep 5

# 5. Start Product Service (8083)
echo -e "${YELLOW}Starting Product Service (port 8083)...${NC}"
cd "$PROJECT_DIR/product-service"
mvn spring-boot:run -DskipTests > "$LOG_DIR/product-service.log" 2>&1 &
echo $! > "$LOG_DIR/product-service.pid"
sleep 5

# 6. Start API Gateway (8080)
echo -e "${YELLOW}Starting API Gateway (port 8080)...${NC}"
cd "$PROJECT_DIR/api-gateway"
mvn spring-boot:run -DskipTests > "$LOG_DIR/api-gateway.log" 2>&1 &
echo $! > "$LOG_DIR/api-gateway.pid"
sleep 5

echo ""
echo -e "${GREEN}=== All Services Started ===${NC}"
echo ""
echo "Service URLs:"
echo "  API Gateway:        http://localhost:8080/swagger-ui.html"
echo "  Auth Service:       http://localhost:8081/swagger-ui.html"
echo "  Category Service:   http://localhost:8082/swagger-ui.html"
echo "  Product Service:    http://localhost:8083/swagger-ui.html"
echo ""
echo "gRPC Ports:"
echo "  Category gRPC:      localhost:9082"
echo ""
echo "Database Management:"
echo "  PgAdmin:            http://localhost:5050 (admin@admin.com / admin)"
echo ""
echo "Database Ports:"
echo "  auth-db:      5432"
echo "  category-db:  5435"
echo "  product-db:   5434"
echo ""
echo "Logs: tail -f logs/<service>.log"
echo "Stop all: ./stop.sh"
