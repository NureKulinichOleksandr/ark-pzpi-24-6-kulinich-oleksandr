#!/bin/bash
set -e

cd "$(dirname "$0")/.."

echo "== Збірка та запуск SensorDesk =="
docker compose -f docker-compose.deploy.yml up -d --build

echo "== Очікування готовності сервера =="
for i in $(seq 1 60); do
  if curl -fsS http://localhost:8080/health >/dev/null 2>&1; then
    echo "Сервер готовий: $(curl -s http://localhost:8080/health)"
    docker compose -f docker-compose.deploy.yml ps
    exit 0
  fi
  sleep 3
done

echo "Сервер не піднявся за очікуваний час" >&2
docker compose -f docker-compose.deploy.yml logs --tail=80 app >&2
exit 1
