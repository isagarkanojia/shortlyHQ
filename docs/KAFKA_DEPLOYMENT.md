# Kafka Deployment Guide

This document explains how to run the Shortly application with Kafka in different deployment scenarios.

## Overview

The Shortly application supports Kafka-based analytics event streaming. There are two main deployment approaches:

1. **Host-based Spring Boot + Containerized Kafka** (Current setup)
2. **Fully containerized** (Both Spring Boot and Kafka in containers)

## Current Setup: Host-based Spring Boot

### Files Used
- `docker-compose.kafka.yml` - Kafka and Kafka UI only
- `shortly/docker-compose.yml` - Spring Boot app with dependencies (Cassandra, Redis)

### Architecture
```
Host Machine (macOS)
├── Spring Boot App (port 2000)
│   └── Connects to: host.docker.internal:9092
├── Docker Containers
│   ├── Kafka (ports 9092, 29092, 9093)
│   ├── Kafka UI (port 8090)
│   ├── Cassandra (port 9042)
│   └── Redis (port 6379)
```

### Running the Current Setup

1. **Start Kafka and Kafka UI:**
   ```bash
   docker-compose -f docker-compose.kafka.yml up -d
   ```

2. **Start application dependencies:**
   ```bash
   docker-compose -f shortly/docker-compose.yml up -d
   ```

3. **Create Kafka topic:**
   ```bash
   docker-compose -f docker-compose.kafka.yml exec -T kafka bash -lc \
     "/opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --create --topic click_events --partitions 6 --replication-factor 1"
   ```

4. **Access points:**
   - Spring Boot App: http://localhost:2000
   - Kafka UI: http://localhost:8090
   - Health check: http://localhost:2000/health/kafka

### Configuration Details

**Kafka Listeners (macOS-optimized):**
- `PLAINTEXT://kafka:29092` - Internal Docker network (for Kafka UI)
- `PLAINTEXT_HOST://host.docker.internal:9092` - External host access (for Spring Boot)

**Spring Boot Kafka Config:**
- Bootstrap servers: `host.docker.internal:9092`
- Topic: `click_events`

## Alternative: Fully Containerized Setup

### Single Docker Compose File

Create `docker-compose.full.yml` for running everything in containers:

```yaml
version: '3.8'

services:
  kafka:
    image: apache/kafka:3.7.0
    container_name: kafka
    ports:
      - "9092:9092"
    environment:
      - KAFKA_PROCESS_ROLES=broker,controller
      - KAFKA_NODE_ID=1
      - KAFKA_CONTROLLER_QUORUM_VOTERS=1@kafka:9093
      - KAFKA_LISTENERS=PLAINTEXT://:29092,PLAINTEXT_HOST://:9092,CONTROLLER://:9093
      - KAFKA_ADVERTISED_LISTENERS=PLAINTEXT://kafka:29092,PLAINTEXT_HOST://localhost:9092
      - KAFKA_LISTENER_SECURITY_PROTOCOL_MAP=CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT,PLAINTEXT_HOST:PLAINTEXT
      - KAFKA_INTER_BROKER_LISTENER_NAME=PLAINTEXT
      - KAFKA_CONTROLLER_LISTENER_NAMES=CONTROLLER
      - KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR=1
      - KAFKA_AUTO_CREATE_TOPICS_ENABLE=true
      - KAFKA_LOG_DIRS=/tmp/kraft-combined-logs
      - CLUSTER_ID=MkU3OEVBNTcwNTJENDM2Qk
    networks:
      - app-network

  kafka-ui:
    image: provectuslabs/kafka-ui:latest
    depends_on:
      - kafka
    ports:
      - "8090:8080"
    environment:
      KAFKA_CLUSTERS_0_NAME: local
      KAFKA_CLUSTERS_0_BOOTSTRAPSERVERS: kafka:29092
    networks:
      - app-network

  cassandra:
    image: cassandra:5.0
    container_name: cassandra
    ports:
      - "9042:9042"
    environment:
      - CASSANDRA_CLUSTER_NAME=urlshortener
      - CASSANDRA_DC=datacenter1
      - CASSANDRA_RACK=rack1
    volumes:
      - cassandra_data:/var/lib/cassandra
    networks:
      - app-network
    healthcheck:
      test: ["CMD-SHELL", "cqlsh -e 'describe keyspaces' || exit 1"]
      interval: 30s
      timeout: 10s
      retries: 5

  redis:
    image: redis:7-alpine
    container_name: redis
    ports:
      - "6379:6379"
    volumes:
      - redis_data:/data
    networks:
      - app-network
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 30s
      timeout: 10s
      retries: 5

  shortly-app:
    build: ./shortly
    container_name: shortly-app
    ports:
      - "2000:2000"
    depends_on:
      cassandra:
        condition: service_healthy
      redis:
        condition: service_healthy
      kafka:
        condition: service_started
    environment:
      - SPRING_CASSANDRA_CONTACT_POINTS=cassandra:9042
      - SPRING_CASSANDRA_KEYSPACE_NAME=urlshortener
      - SPRING_CASSANDRA_LOCAL_DATACENTER=datacenter1
      - SPRING_CASSANDRA_PORT=9042
      - SPRING_DATA_REDIS_HOST=redis
      - SPRING_DATA_REDIS_PORT=6379
      - SHORTLY_BASE_URL=${SHORTLY_BASE_URL:-http://localhost:2000}
      - SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:29092
      - SHORTLY_ANALYTICS_TOPIC=click_events
    networks:
      - app-network

volumes:
  cassandra_data:
  redis_data:

networks:
  app-network:
    driver: bridge
```

### Running Fully Containerized

1. **Start all services:**
   ```bash
   docker-compose -f docker-compose.full.yml up -d
   ```

2. **Setup Cassandra schema:**
   ```bash
   docker-compose -f docker-compose.full.yml exec -T cassandra cqlsh -e "
   CREATE KEYSPACE IF NOT EXISTS urlshortener WITH replication = {'class':'SimpleStrategy','replication_factor':1};
   CREATE TABLE IF NOT EXISTS urlshortener.urls (short_code TEXT PRIMARY KEY, original_url TEXT, created_at TIMESTAMP);"
   ```

3. **Access points:** Same as current setup

### Key Differences

| Aspect | Current Setup | Fully Containerized |
|--------|---------------|-------------------|
| Spring Boot | Host machine | Docker container |
| Kafka connection | `host.docker.internal:9092` | `kafka:29092` |
| Development | Easier debugging | Consistent environment |
| Resource usage | Lower (no app container) | Higher (all containers) |

## Troubleshooting

### Common Issues

1. **Kafka connection failed**
   - Check if Kafka is running: `docker-compose -f docker-compose.kafka.yml ps`
   - Verify listeners configuration matches your setup

2. **Topic not found**
   - Create topic manually or ensure `KAFKA_AUTO_CREATE_TOPICS_ENABLE=true`

3. **macOS networking issues**
   - Use `host.docker.internal` instead of `localhost` for container-to-host communication

### Health Checks

- **Kafka**: `curl http://localhost:2000/health/kafka`
- **Comprehensive**: `curl http://localhost:2000/health/comprehensive`
- **Kafka UI**: http://localhost:8090

### Monitoring Events

View Kafka messages:
```bash
docker-compose -f docker-compose.kafka.yml exec -T kafka bash -lc \
  "/opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic click_events --from-beginning --timeout-ms 5000"
```

## Production Considerations

1. **Security**: Add authentication and SSL/TLS
2. **Persistence**: Configure proper volume mounts for Kafka logs
3. **Monitoring**: Add Prometheus metrics and alerting
4. **Scaling**: Consider multi-broker Kafka setup
5. **Retention**: Set appropriate topic retention policies
