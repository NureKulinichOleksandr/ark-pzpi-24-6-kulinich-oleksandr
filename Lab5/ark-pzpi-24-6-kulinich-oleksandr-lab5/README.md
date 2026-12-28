# Розгортання SensorDesk (лабораторна робота №5)

Система складається з двох контейнерів:
- `sensordesk-db` — PostgreSQL 16 (volume `sensordesk-pgdata`);
- `sensordesk-app` — Spring Boot застосунок (Dockerfile у проєкті `Lab2/.../sensordesk-server`).

## Запуск

Найпростіше — з каталогу серверного проєкту:

```bash
cd Lab2/ark-pzpi-24-6-kulinich-oleksandr-lab2/sensordesk-server
./scripts/deploy.sh
# або вручну:
docker compose -f docker-compose.deploy.yml up -d --build
docker compose -f docker-compose.deploy.yml ps
curl http://localhost:8080/health
```

Swagger UI: http://localhost:8080/swagger-ui/index.html

## IoT-клієнт (Wokwi)

Wokwi Public Gateway не бачить localhost, тому піднімаємо тунель:

```bash
cloudflared tunnel --url http://localhost:8080
```

У Serial-консолі Wokwi:

```
set server https://<tunnel>.trycloudflare.com
set key sensordesk-demo-key-001
status
selftest
```

Деталі — у звіті `Lab5/ark-pzpi-24-6-kulinich-oleksandr-lab5.txt`.
