#!/usr/bin/env bash
# Build and start all four services locally. Logs land in logs/, PIDs in logs/*.pid.
set -euo pipefail
cd "$(dirname "$0")/.."

mvn -q clean package -DskipTests
mkdir -p logs

start() {
  local name="$1" jar="$2"
  java -jar "$jar" > "logs/${name}.log" 2>&1 &
  echo $! > "logs/${name}.pid"
  echo "started ${name} (pid $!)"
}

start auth-service      auth-service/target/auth-service-1.0.0.jar
start inventory-service inventory-service/target/inventory-service-1.0.0.jar
start order-service     order-service/target/order-service-1.0.0.jar
start gateway           gateway/target/gateway-1.0.0.jar

echo
echo "Gateway:   http://localhost:8080/health"
echo "Auth:      http://localhost:8081/health"
echo "Inventory: http://localhost:8082/health"
echo "Orders:    http://localhost:8083/health"
echo "Stop with: kill \$(cat logs/*.pid)"
