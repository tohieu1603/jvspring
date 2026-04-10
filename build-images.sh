#!/bin/bash
set -e
REGISTRY=${1:-"microservices"}
VERSION=${2:-"latest"}
JAVA_HOME=$(/usr/libexec/java_home -v 21)
export JAVA_HOME

echo "=== Building Maven packages ==="
mvn package -DskipTests -q

echo "=== Building Docker images ==="
services=(auth-service catalog-service inventory-service cart-service order-service user-profile-service payment-service notification-service review-service voucher-service shipping-service search-service wishlist-service flash-sale-service analytics-service recommendation-service api-gateway eureka-server)

for svc in "${services[@]}"; do
    echo "Building ${svc}..."
    docker build -t ${REGISTRY}/${svc}:${VERSION} ./${svc}/
done

echo ""
echo "=== All ${#services[@]} images built! ==="
docker images | grep ${REGISTRY}
