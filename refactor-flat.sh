#!/bin/bash
set -e

BASE="/Users/admin/HieuTo/Base/microservices-platform"
export JAVA_HOME=$(/usr/libexec/java_home -v 21)

# Services to refactor (NOT auth, catalog, inventory, cart, order, payment - they keep DDD)
SERVICES=(
  "review-service:review_service"
  "notification-service:notification_service"
  "shipping-service:shipping_service"
  "wishlist-service:wishlist_service"
  "voucher-service:voucher_service"
  "flash-sale-service:flash_sale_service"
  "analytics-service:analytics_service"
  "recommendation-service:recommendation_service"
  "search-service:search_service"
)
# user-profile-service already flat

for entry in "${SERVICES[@]}"; do
  SVC="${entry%%:*}"
  PKG="${entry##*:}"
  SRC="$BASE/$SVC/src/main/java/com/example/$PKG"
  
  echo "=== Refactoring $SVC ==="
  
  # Skip if already flat (no domain/ or application/ dir)
  if [ ! -d "$SRC/domain" ] && [ ! -d "$SRC/application" ] && [ ! -d "$SRC/infrastructure" ] && [ ! -d "$SRC/interfaces" ]; then
    echo "  Already flat, skipping"
    continue
  fi
  
  # Create flat dirs
  mkdir -p "$SRC/entity" "$SRC/repository" "$SRC/service" "$SRC/controller" "$SRC/dto" "$SRC/kafka" "$SRC/client" "$SRC/ai"
  
  # Move entity files
  find "$SRC/domain/entity" "$SRC/infrastructure/persistence/jpa/entity" "$SRC/infrastructure/persistence" -maxdepth 1 -name "*Entity.java" -o -name "*Record.java" -o -name "*Participation.java" 2>/dev/null | while read f; do
    [ -f "$f" ] || continue
    FNAME=$(basename "$f")
    echo "  Moving entity: $FNAME"
    sed "s/^package com\.example\.${PKG}\.[^;]*/package com.example.${PKG}.entity/" "$f" > "$SRC/entity/$FNAME"
  done
  
  # Move repository files
  find "$SRC/domain/repository" "$SRC/infrastructure/persistence/jpa/repository" "$SRC/infrastructure/persistence" -maxdepth 1 -name "*Repository.java" 2>/dev/null | while read f; do
    [ -f "$f" ] || continue
    FNAME=$(basename "$f")
    echo "  Moving repo: $FNAME"
    sed -e "s/^package com\.example\.${PKG}\.[^;]*/package com.example.${PKG}.repository/" \
        -e "s/com\.example\.${PKG}\.domain\.entity/com.example.${PKG}.entity/g" \
        -e "s/com\.example\.${PKG}\.infrastructure\.persistence\.jpa\.entity/com.example.${PKG}.entity/g" \
        -e "s/com\.example\.${PKG}\.infrastructure\.persistence/com.example.${PKG}.entity/g" \
        "$f" > "$SRC/repository/$FNAME"
  done
  
  # Move service files
  find "$SRC/application/service" "$SRC/application" -maxdepth 1 -name "*Service.java" -o -name "*ApplicationService.java" 2>/dev/null | while read f; do
    [ -f "$f" ] || continue
    FNAME=$(basename "$f")
    echo "  Moving service: $FNAME"
    sed -e "s/^package com\.example\.${PKG}\.[^;]*/package com.example.${PKG}.service/" \
        -e "s/com\.example\.${PKG}\.domain\.entity/com.example.${PKG}.entity/g" \
        -e "s/com\.example\.${PKG}\.domain\.repository/com.example.${PKG}.repository/g" \
        -e "s/com\.example\.${PKG}\.infrastructure\.persistence\.jpa\.entity/com.example.${PKG}.entity/g" \
        -e "s/com\.example\.${PKG}\.infrastructure\.persistence\.jpa\.repository/com.example.${PKG}.repository/g" \
        -e "s/com\.example\.${PKG}\.infrastructure\.persistence/com.example.${PKG}.repository/g" \
        -e "s/com\.example\.${PKG}\.infrastructure\.client/com.example.${PKG}.client/g" \
        -e "s/com\.example\.${PKG}\.infrastructure\.ai/com.example.${PKG}.ai/g" \
        -e "s/com\.example\.${PKG}\.infrastructure\.kafka/com.example.${PKG}.kafka/g" \
        -e "s/com\.example\.${PKG}\.application\.dto/com.example.${PKG}.dto/g" \
        "$f" > "$SRC/service/$FNAME"
  done
  
  # Move DTO files
  find "$SRC/application/dto" -maxdepth 1 -name "*.java" 2>/dev/null | while read f; do
    [ -f "$f" ] || continue
    FNAME=$(basename "$f")
    echo "  Moving dto: $FNAME"
    sed -e "s/^package com\.example\.${PKG}\.[^;]*/package com.example.${PKG}.dto/" \
        -e "s/com\.example\.${PKG}\.domain\.entity/com.example.${PKG}.entity/g" \
        -e "s/com\.example\.${PKG}\.infrastructure\.persistence/com.example.${PKG}.entity/g" \
        "$f" > "$SRC/dto/$FNAME"
  done
  
  # Move controller files
  find "$SRC/interfaces/rest" -maxdepth 1 -name "*Controller.java" 2>/dev/null | while read f; do
    [ -f "$f" ] || continue
    FNAME=$(basename "$f")
    echo "  Moving controller: $FNAME"
    sed -e "s/^package com\.example\.${PKG}\.[^;]*/package com.example.${PKG}.controller/" \
        -e "s/com\.example\.${PKG}\.application\.service/com.example.${PKG}.service/g" \
        -e "s/com\.example\.${PKG}\.application\.dto/com.example.${PKG}.dto/g" \
        -e "s/com\.example\.${PKG}\.domain\.entity/com.example.${PKG}.entity/g" \
        -e "s/com\.example\.${PKG}\.infrastructure\.ai/com.example.${PKG}.ai/g" \
        -e "s/com\.example\.${PKG}\.infrastructure\.client/com.example.${PKG}.client/g" \
        "$f" > "$SRC/controller/$FNAME"
  done
  
  # Move Kafka files
  find "$SRC/infrastructure/kafka" -maxdepth 1 -name "*.java" 2>/dev/null | while read f; do
    [ -f "$f" ] || continue
    FNAME=$(basename "$f")
    echo "  Moving kafka: $FNAME"
    sed -e "s/^package com\.example\.${PKG}\.[^;]*/package com.example.${PKG}.kafka/" \
        -e "s/com\.example\.${PKG}\.application\.service/com.example.${PKG}.service/g" \
        -e "s/com\.example\.${PKG}\.application\.dto/com.example.${PKG}.dto/g" \
        -e "s/com\.example\.${PKG}\.domain\.entity/com.example.${PKG}.entity/g" \
        "$f" > "$SRC/kafka/$FNAME"
  done
  
  # Move client files
  find "$SRC/infrastructure/client" -maxdepth 1 -name "*.java" 2>/dev/null | while read f; do
    [ -f "$f" ] || continue
    FNAME=$(basename "$f")
    echo "  Moving client: $FNAME"
    sed -e "s/^package com\.example\.${PKG}\.[^;]*/package com.example.${PKG}.client/" \
        "$f" > "$SRC/client/$FNAME"
  done
  
  # Move AI files
  find "$SRC/infrastructure/ai" -maxdepth 1 -name "*.java" 2>/dev/null | while read f; do
    [ -f "$f" ] || continue
    FNAME=$(basename "$f")
    echo "  Moving ai: $FNAME"
    sed -e "s/^package com\.example\.${PKG}\.[^;]*/package com.example.${PKG}.ai/" \
        "$f" > "$SRC/ai/$FNAME"
  done
  
  # Move event/enums files to appropriate places
  find "$SRC/domain/enums" "$SRC/domain" -maxdepth 1 -name "*.java" ! -name "*Entity.java" ! -name "*Repository.java" 2>/dev/null | while read f; do
    [ -f "$f" ] || continue
    FNAME=$(basename "$f")
    echo "  Moving enum/domain: $FNAME → entity/"
    sed -e "s/^package com\.example\.${PKG}\.[^;]*/package com.example.${PKG}.entity/" \
        "$f" > "$SRC/entity/$FNAME"
  done
  
  # Move infrastructure/event publisher files to kafka/
  find "$SRC/infrastructure/event" -maxdepth 1 -name "*.java" 2>/dev/null | while read f; do
    [ -f "$f" ] || continue
    FNAME=$(basename "$f")
    echo "  Moving event publisher: $FNAME → kafka/"
    sed -e "s/^package com\.example\.${PKG}\.[^;]*/package com.example.${PKG}.kafka/" \
        -e "s/com\.example\.${PKG}\.domain\.entity/com.example.${PKG}.entity/g" \
        -e "s/com\.example\.${PKG}\.application\.dto/com.example.${PKG}.dto/g" \
        "$f" > "$SRC/kafka/$FNAME"
  done
  
  # Clean empty dirs
  find "$SRC/entity" "$SRC/repository" "$SRC/service" "$SRC/controller" "$SRC/dto" "$SRC/kafka" "$SRC/client" "$SRC/ai" -maxdepth 0 -empty -exec rmdir {} \; 2>/dev/null || true
  
  # Delete old directories
  rm -rf "$SRC/domain" "$SRC/application" "$SRC/infrastructure" "$SRC/interfaces"
  
  echo "  Done: $SVC"
  echo ""
done

echo "=== All services refactored ==="
echo "Run build verify: cd $BASE && mvn compile -q"
