#!/bin/bash

# =============================================================================
# API Test Script - Test all available endpoints
# =============================================================================
# Usage:
#   ./test-api.sh              - Run all tests
#   ./test-api.sh auth         - Test auth-service only
#   ./test-api.sh category     - Test category-service only
#   ./test-api.sh product      - Test product-service only
#   ./test-api.sh health       - Check health of all services
# =============================================================================

set -e

# Colors
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
RED='\033[0;31m'
NC='\033[0m'

# Base URLs
AUTH_URL="http://localhost:8081"
CATEGORY_URL="http://localhost:8082"
PRODUCT_URL="http://localhost:8083"
GATEWAY_URL="http://localhost:8080"

# Global variables for test data
ACCESS_TOKEN=""
USER_ID=""
CATEGORY_ID=""
PRODUCT_ID=""

# Helper functions
print_header() {
    echo ""
    echo -e "${BLUE}=============================================${NC}"
    echo -e "${BLUE}$1${NC}"
    echo -e "${BLUE}=============================================${NC}"
}

print_test() {
    echo -e "${YELLOW}Testing: $1${NC}"
}

print_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

print_error() {
    echo -e "${RED}✗ $1${NC}"
}

print_response() {
    echo -e "${NC}Response: $1${NC}"
}

# Check if a service is healthy
check_health() {
    local url=$1
    local name=$2

    if curl -s --connect-timeout 5 "$url/actuator/health" > /dev/null 2>&1; then
        print_success "$name is healthy"
        return 0
    else
        print_error "$name is not responding"
        return 1
    fi
}

# =============================================================================
# Auth Service Tests
# =============================================================================
test_auth() {
    print_header "Testing Auth Service ($AUTH_URL)"

    # Use default admin user (created by DataInitializer)
    # Admin credentials: admin / admin123
    print_test "POST /api/auth/login (admin user)"
    LOGIN_RESPONSE=$(curl -s -X POST "$AUTH_URL/api/auth/login" \
        -H "Content-Type: application/json" \
        -d '{
            "username": "admin",
            "password": "admin123"
        }')

    if echo "$LOGIN_RESPONSE" | grep -q "accessToken"; then
        print_success "Login successful"
        ACCESS_TOKEN=$(echo "$LOGIN_RESPONSE" | grep -o '"accessToken":"[^"]*"' | cut -d'"' -f4)
        USER_ID=$(echo "$LOGIN_RESPONSE" | grep -o '"userId":[0-9]*' | cut -d':' -f2)
        echo "  Token: ${ACCESS_TOKEN:0:50}..."
        echo "  User ID: $USER_ID"
    else
        print_error "Login failed"
        print_response "$LOGIN_RESPONSE"
    fi

    # 3. Validate token
    if [ -n "$ACCESS_TOKEN" ]; then
        print_test "GET /api/auth/validate"
        VALIDATE_RESPONSE=$(curl -s "$AUTH_URL/api/auth/validate?token=$ACCESS_TOKEN")
        if echo "$VALIDATE_RESPONSE" | grep -q "true"; then
            print_success "Token is valid"
        else
            print_error "Token validation failed"
        fi
    fi
}

# =============================================================================
# Category Service Tests
# =============================================================================
test_category() {
    print_header "Testing Category Service ($CATEGORY_URL)"

    if [ -z "$ACCESS_TOKEN" ]; then
        print_error "No access token. Run auth tests first."
        return 1
    fi

    AUTH_HEADER="Authorization: Bearer $ACCESS_TOKEN"

    # 1. Create category
    print_test "POST /api/categories"
    CREATE_RESPONSE=$(curl -s -X POST "$CATEGORY_URL/api/categories" \
        -H "Content-Type: application/json" \
        -H "$AUTH_HEADER" \
        -d '{
            "name": "Electronics",
            "description": "Electronic devices and gadgets",
            "sortOrder": 1
        }')

    if echo "$CREATE_RESPONSE" | grep -q '"id"'; then
        print_success "Category created"
        CATEGORY_ID=$(echo "$CREATE_RESPONSE" | grep -o '"id":[0-9]*' | head -1 | cut -d':' -f2)
        echo "  Category ID: $CATEGORY_ID"
    else
        # Category might exist, get from list
        print_test "Category might exist, fetching list..."
    fi

    # 2. Get all categories
    print_test "GET /api/categories"
    LIST_RESPONSE=$(curl -s "$CATEGORY_URL/api/categories" \
        -H "$AUTH_HEADER")

    if echo "$LIST_RESPONSE" | grep -q '"data"'; then
        print_success "Categories listed"
        CATEGORY_ID=$(echo "$LIST_RESPONSE" | grep -o '"id":[0-9]*' | head -1 | cut -d':' -f2)
        COUNT=$(echo "$LIST_RESPONSE" | grep -o '"id"' | wc -l)
        echo "  Total categories: $COUNT"
        echo "  First Category ID: $CATEGORY_ID"
    else
        print_error "Failed to list categories"
        print_response "$LIST_RESPONSE"
    fi

    # 3. Get category by ID
    if [ -n "$CATEGORY_ID" ]; then
        print_test "GET /api/categories/$CATEGORY_ID"
        GET_RESPONSE=$(curl -s "$CATEGORY_URL/api/categories/$CATEGORY_ID" \
            -H "$AUTH_HEADER")

        if echo "$GET_RESPONSE" | grep -q '"name"'; then
            print_success "Category retrieved"
            NAME=$(echo "$GET_RESPONSE" | grep -o '"name":"[^"]*"' | cut -d'"' -f4)
            echo "  Name: $NAME"
        else
            print_error "Failed to get category"
        fi
    fi

    # 4. Update category
    if [ -n "$CATEGORY_ID" ]; then
        print_test "PUT /api/categories/$CATEGORY_ID"
        UPDATE_RESPONSE=$(curl -s -X PUT "$CATEGORY_URL/api/categories/$CATEGORY_ID" \
            -H "Content-Type: application/json" \
            -H "$AUTH_HEADER" \
            -d '{
                "name": "Electronics & Gadgets",
                "description": "Updated description",
                "sortOrder": 1
            }')

        if echo "$UPDATE_RESPONSE" | grep -q '"name":"Electronics'; then
            print_success "Category updated"
        else
            print_error "Failed to update category"
        fi
    fi

    # 5. Get child categories
    print_test "GET /api/categories/children"
    CHILDREN_RESPONSE=$(curl -s "$CATEGORY_URL/api/categories/children" \
        -H "$AUTH_HEADER")

    if echo "$CHILDREN_RESPONSE" | grep -q '"data"'; then
        print_success "Child categories retrieved"
    else
        print_error "Failed to get child categories"
    fi
}

# =============================================================================
# Product Service Tests
# =============================================================================
test_product() {
    print_header "Testing Product Service ($PRODUCT_URL)"

    if [ -z "$ACCESS_TOKEN" ]; then
        print_error "No access token. Run auth tests first."
        return 1
    fi

    if [ -z "$CATEGORY_ID" ]; then
        print_error "No category ID. Run category tests first."
        return 1
    fi

    AUTH_HEADER="Authorization: Bearer $ACCESS_TOKEN"

    # 1. Create product with variant
    print_test "POST /api/products"
    CREATE_RESPONSE=$(curl -s -X POST "$PRODUCT_URL/api/products" \
        -H "Content-Type: application/json" \
        -H "$AUTH_HEADER" \
        -d "{
            \"name\": \"iPhone 15 Pro\",
            \"desc\": \"Latest Apple smartphone with A17 Pro chip\",
            \"catId\": $CATEGORY_ID,
            \"brand\": \"Apple\",
            \"thumb\": \"https://example.com/iphone.jpg\",
            \"images\": [\"https://example.com/iphone1.jpg\", \"https://example.com/iphone2.jpg\"],
            \"variants\": [
                {
                    \"sku\": \"IP15P-256-BLK\",
                    \"price\": 999.00,
                    \"cost\": 750.00,
                    \"salePrice\": 949.00,
                    \"qty\": 100,
                    \"weight\": 0.187,
                    \"attrs\": [
                        {\"attrId\": 1, \"valText\": \"Black\"},
                        {\"attrId\": 2, \"valText\": \"256GB\"}
                    ]
                }
            ]
        }")

    if echo "$CREATE_RESPONSE" | grep -q '"id"'; then
        print_success "Product created"
        PRODUCT_ID=$(echo "$CREATE_RESPONSE" | grep -o '"id":[0-9]*' | head -1 | cut -d':' -f2)
        echo "  Product ID: $PRODUCT_ID"
    else
        print_error "Failed to create product"
        print_response "$CREATE_RESPONSE"
    fi

    # 2. List products
    print_test "GET /api/products"
    LIST_RESPONSE=$(curl -s "$PRODUCT_URL/api/products" \
        -H "$AUTH_HEADER")

    if echo "$LIST_RESPONSE" | grep -q '"content"'; then
        print_success "Products listed"
        if [ -z "$PRODUCT_ID" ]; then
            PRODUCT_ID=$(echo "$LIST_RESPONSE" | grep -o '"id":[0-9]*' | head -1 | cut -d':' -f2)
        fi
    else
        print_error "Failed to list products"
    fi

    # 3. Get product by ID
    if [ -n "$PRODUCT_ID" ]; then
        print_test "GET /api/products/$PRODUCT_ID"
        GET_RESPONSE=$(curl -s "$PRODUCT_URL/api/products/$PRODUCT_ID" \
            -H "$AUTH_HEADER")

        if echo "$GET_RESPONSE" | grep -q '"name"'; then
            print_success "Product retrieved"
            NAME=$(echo "$GET_RESPONSE" | grep -o '"name":"[^"]*"' | cut -d'"' -f4)
            echo "  Name: $NAME"
        else
            print_error "Failed to get product"
        fi
    fi

    # 4. Search products
    print_test "GET /api/products/search?q=iPhone"
    SEARCH_RESPONSE=$(curl -s "$PRODUCT_URL/api/products/search?q=iPhone" \
        -H "$AUTH_HEADER")

    if echo "$SEARCH_RESPONSE" | grep -q '"content"'; then
        print_success "Search completed"
    else
        print_error "Search failed"
    fi

    # 5. Get products by category
    print_test "GET /api/products/cat/$CATEGORY_ID"
    CAT_RESPONSE=$(curl -s "$PRODUCT_URL/api/products/cat/$CATEGORY_ID" \
        -H "$AUTH_HEADER")

    if echo "$CAT_RESPONSE" | grep -q '"content"'; then
        print_success "Products by category retrieved"
    else
        print_error "Failed to get products by category"
    fi

    # 6. Update product
    if [ -n "$PRODUCT_ID" ]; then
        print_test "PUT /api/products/$PRODUCT_ID"
        UPDATE_RESPONSE=$(curl -s -X PUT "$PRODUCT_URL/api/products/$PRODUCT_ID" \
            -H "Content-Type: application/json" \
            -H "$AUTH_HEADER" \
            -d "{
                \"name\": \"iPhone 15 Pro Max\",
                \"desc\": \"Updated description\",
                \"catId\": $CATEGORY_ID,
                \"brand\": \"Apple\",
                \"status\": \"ACTIVE\"
            }")

        if echo "$UPDATE_RESPONSE" | grep -q '"name"'; then
            print_success "Product updated"
        else
            print_error "Failed to update product"
        fi
    fi
}

# =============================================================================
# Health Check
# =============================================================================
test_health() {
    print_header "Health Check"

    check_health "$AUTH_URL" "Auth Service"
    check_health "$CATEGORY_URL" "Category Service"
    check_health "$PRODUCT_URL" "Product Service"
    check_health "$GATEWAY_URL" "API Gateway"
}

# =============================================================================
# Main
# =============================================================================
print_header "Microservices Platform API Tests"
echo "Auth:     $AUTH_URL"
echo "Category: $CATEGORY_URL"
echo "Product:  $PRODUCT_URL"
echo "Gateway:  $GATEWAY_URL"

case "${1:-all}" in
    health)
        test_health
        ;;
    auth)
        test_auth
        ;;
    category)
        test_auth
        test_category
        ;;
    product)
        test_auth
        test_category
        test_product
        ;;
    all)
        test_health
        test_auth
        test_category
        test_product

        print_header "Test Summary"
        echo "All tests completed!"
        echo ""
        echo "Test Data:"
        echo "  User ID:     $USER_ID"
        echo "  Category ID: $CATEGORY_ID"
        echo "  Product ID:  $PRODUCT_ID"
        ;;
    *)
        echo "Usage: $0 {all|health|auth|category|product}"
        exit 1
        ;;
esac
