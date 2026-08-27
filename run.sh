#!/usr/bin/env bash
set -euo pipefail
mvn clean package
exec java -jar target/mini-redis-1.0.0.jar "${1:-6379}"
