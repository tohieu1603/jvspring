#!/bin/bash
set -e
echo "=== Deploying Microservices Platform to Kubernetes ==="

echo "1. Creating namespace..."
kubectl apply -f namespace.yml

echo "2. Applying config & secrets..."
kubectl apply -f config/

echo "3. Deploying infrastructure..."
kubectl apply -f infra/

echo "4. Waiting for infra to be ready..."
kubectl -n microservices wait --for=condition=ready pod -l app=redis --timeout=120s 2>/dev/null || echo "   Waiting for Redis..."
sleep 10
echo "   Infrastructure deploying..."

echo "5. Deploying Eureka Server..."
kubectl apply -f services/eureka-server.yml
echo "   Waiting for Eureka..."
sleep 15

echo "6. Deploying all services..."
for f in services/*.yml; do
    [ "$(basename $f)" = "eureka-server.yml" ] && continue
    [ "$(basename $f)" = "ingress.yml" ] && continue
    echo "   Applying $(basename $f)"
    kubectl apply -f "$f"
done

echo "7. Applying Ingress..."
kubectl apply -f services/ingress.yml

echo ""
echo "=== Deployment complete ==="
echo "Run: kubectl get pods -n microservices"
echo "Gateway: kubectl -n microservices port-forward svc/api-gateway 8080:8080"
