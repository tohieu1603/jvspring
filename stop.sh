#!/bin/bash

# =============================================================================
# Stop all services
# =============================================================================

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
LOG_DIR="$PROJECT_DIR/logs"

RED='\033[0;31m'
GREEN='\033[0;32m'
NC='\033[0m'

echo -e "${RED}=== Stopping All Services ===${NC}"

# Kill Java processes by PID files
for service in auth-service category-service product-service api-gateway eureka-server; do
    PID_FILE="$LOG_DIR/$service.pid"
    if [ -f "$PID_FILE" ]; then
        PID=$(cat "$PID_FILE")
        if ps -p $PID > /dev/null 2>&1; then
            kill $PID 2>/dev/null
            echo -e "${GREEN}✓ Stopped $service (PID: $PID)${NC}"
        fi
        rm -f "$PID_FILE"
    fi
done

# Kill any remaining spring-boot processes
pkill -f "spring-boot:run" 2>/dev/null || true
pkill -f "auth-service" 2>/dev/null || true
pkill -f "category-service" 2>/dev/null || true
pkill -f "product-service" 2>/dev/null || true
pkill -f "api-gateway" 2>/dev/null || true
pkill -f "eureka-server" 2>/dev/null || true

# Stop Docker containers
cd "$PROJECT_DIR"
docker-compose down 2>/dev/null || true

echo -e "${GREEN}✓ All services stopped${NC}"
