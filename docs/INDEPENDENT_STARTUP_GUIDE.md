# ShortlyHQ Service Startup Guide

This guide provides step-by-step instructions to start the ShortlyHQ services independently.

## Prerequisites
- Docker and Docker Compose installed
- All required Docker images built
- Sufficient system resources (CPU, memory, disk space)

---

## 1. Starting Kafka Stack

### Command
```bash
# From the project root directory
docker-compose -f docker-compose.kafka.yml up -d
```

### Verification
1. Check Kafka UI: http://localhost:8090
2. Verify Kafka broker is running:
   ```bash
   docker ps | grep kafka
   ```

### Notes
- Creates a persistent volume for Kafka data
- Auto-creates topics if they don't exist
- Accessible at `localhost:9092`

---

## 2. Starting URL Shortener (Producer) Stack

### Command
```bash
# From the project root directory
docker-compose -f docker-compose.shortly.yml up -d
```

### Verification
1. Check service health: http://localhost:2000/health
2. Verify Kafka connection: http://localhost:2000/health/kafka
3. Check running containers:
   ```bash
   docker ps | grep shortly
   ```

### Notes
- Depends on Kafka being available
- Auto-connects to Kafka at `host.docker.internal:9092`
- API available at `http://localhost:2000`

---

## 3. Starting Analytics (Consumer) Stack

### Command
```bash
# From the project root directory
docker-compose -f docker-compose.analytics.yml up -d
```

### Verification
1. Check ClickHouse UI: http://localhost:8124
2. Verify consumer is running:
   ```bash
   docker logs analytics-consumer
   ```
3. Check message processing in Kafka UI: http://localhost:8090

### Notes
- Depends on both Kafka and ClickHouse
- Auto-subscribes to `click_events` topic
- Processes messages as they arrive

---

## Stopping Services

To stop all services:
```bash
# Stop analytics stack
docker-compose -f docker-compose.analytics.yml down

# From the shortly directory
cd shortly
docker-compose down

# Stop Kafka stack
cd ..
docker-compose -f docker-compose.kafka.yml down
```

## Troubleshooting

### Kafka Issues
- If topics aren't created automatically, create them manually in Kafka UI
- Check logs: `docker-compose -f docker-compose.kafka.yml logs -f`

### Consumer Issues
- Check logs: `docker logs analytics-consumer`
- Verify topic subscription in logs
- Check ClickHouse connection

### Producer Issues
- Check logs: `docker logs shortly-app`
- Verify Kafka connection in logs
- Check health endpoints

---

## Environment Variables

### Kafka Stack
- `KAFKA_AUTO_CREATE_TOPICS_ENABLE`: Set to `true` for auto topic creation
- `KAFKA_ADVERTISED_LISTENERS`: Configure for your network setup

### URL Shortener
- `SPRING_KAFKA_BOOTSTRAP_SERVERS`: Kafka bootstrap servers
- `SHORTLY_ANALYTICS_TOPIC`: Topic name for click events

### Analytics Consumer
- `SPRING_KAFKA_BOOTSTRAP_SERVERS`: Kafka bootstrap servers
- `CLICKHOUSE_URL`: ClickHouse connection URL
- `ANALYTICS_TOPIC`: Topic to consume messages from
