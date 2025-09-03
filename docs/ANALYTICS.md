# Shortly Analytics: Kafka + ClickHouse Design

## Purpose
Track redirect clicks with geo and device analytics while keeping the redirect path ultra-fast. Writes are async via Kafka; analytics are stored and queried from ClickHouse. Optional Redis provides cached reads for hot queries.

## High-Level Architecture

```mermaid
graph TD
    A[Client] -->|1. GET /{code}| B[Short URL Service]
    B -->|2. 301/302 Redirect| A
    B -->|3. Async send ClickEvent| K[(Kafka: click_events)]
    K -->|4. Consume & Transform| C[Analytics Consumer Service]
    C -->|5. Batch insert| CH[(ClickHouse)]
    CH -->|6. Aggregations & Views| CHV[Materialized Views]
    CHV -->|7. Query| API[Analytics API]
    API -->|8. Cache (optional)| R[(Redis)]
    API -->|9. Charts| D[Dashboard]
```

### Responsibilities
- Short URL Service: Fast redirects; publish `ClickEvent` to Kafka asynchronously.
- Kafka: Buffer and fan-out; 3+ partitions for throughput.
- Analytics Consumer Service: Independent service; consume, enrich, batch insert to ClickHouse.
- ClickHouse: Time-series OLAP; materialized views for fast reads.
- Analytics API: Query ClickHouse (and Redis cache) for dashboards/reports.
- Redis (optional): Cache hot aggregates to reduce CH load.

## Data Model (ClickHouse)

```sql
-- Base events table
CREATE TABLE IF NOT EXISTS events (
  event_time       DateTime DEFAULT now(),
  link_id          String,
  request_id       UUID,
  ip               IPv6,
  user_agent       String,
  country          LowCardinality(String),
  region           LowCardinality(String),
  city             String,
  device_type      LowCardinality(String), -- mobile/desktop/tablet/bot
  os               LowCardinality(String),
  browser          LowCardinality(String),
  referer          String,
  utm_source       LowCardinality(String),
  utm_medium       LowCardinality(String),
  utm_campaign     LowCardinality(String)
) ENGINE = MergeTree()
PARTITION BY toYYYYMMDD(event_time)
ORDER BY (toStartOfHour(event_time), link_id)
TTL event_time + INTERVAL 180 DAY DELETE
SETTINGS index_granularity = 8192;

-- Example hourly rollup
CREATE MATERIALIZED VIEW IF NOT EXISTS mv_hourly TO hourly_metrics AS
SELECT
  toStartOfHour(event_time) AS hour,
  link_id,
  count() AS clicks,
  uniqExact(ip) AS unique_ips,
  countIf(device_type = 'mobile') AS mobile_clicks
FROM events
GROUP BY hour, link_id;

CREATE TABLE IF NOT EXISTS hourly_metrics (
  hour       DateTime,
  link_id    String,
  clicks     UInt64,
  unique_ips UInt64,
  mobile_clicks UInt64
) ENGINE = SummingMergeTree()
ORDER BY (hour, link_id);
```

Notes:
- Use IPv6 type to store IPv4-mapped + IPv6 uniformly (store-hash if privacy required).
- LowCardinality reduces memory for repeated string values.
- Adjust TTL to your retention policy.

## Kafka Topics
- Topic: `click_events`
  - Partitions: 6 (start small; scale with traffic)
  - Key: `link_id` (keeps ordering per link for idempotency if needed)
  - Retention: 7 days (or until CH confirms ingestion)

## Local Setup (Docker Compose)

### Kafka (single-broker for local dev)
```yaml
# docker-compose.kafka.yml
version: '3.8'
services:
  zookeeper:
    image: confluentinc/cp-zookeeper:7.3.0
    environment:
      ZOOKEEPER_CLIENT_PORT: 2181
      ZOOKEEPER_TICK_TIME: 2000
    ports: ["2181:2181"]

  kafka:
    image: confluentinc/cp-kafka:7.3.0
    depends_on: [zookeeper]
    ports: ["9092:9092"]
    environment:
      KAFKA_BROKER_ID: 1
      KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:29092,PLAINTEXT_HOST://localhost:9092
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: PLAINTEXT:PLAINTEXT,PLAINTEXT_HOST:PLAINTEXT
      KAFKA_INTER_BROKER_LISTENER_NAME: PLAINTEXT
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
      KAFKA_AUTO_CREATE_TOPICS_ENABLE: "true"
  kafka-ui:
    image: provectuslabs/kafka-ui:latest
    ports: ["8080:8080"]
    environment:
      KAFKA_CLUSTERS_0_NAME: local
      KAFKA_CLUSTERS_0_BOOTSTRAPSERVERS: kafka:29092
    depends_on: [kafka]
```

### ClickHouse
```yaml
# docker-compose.clickhouse.yml
version: '3.8'
services:
  clickhouse:
    image: clickhouse/clickhouse-server:24.3
    ulimits:
      nofile:
        soft: 262144
        hard: 262144
    ports:
      - "8123:8123"  # HTTP
      - "9000:9000"  # Native
    environment:
      CLICKHOUSE_DB: analytics
      CLICKHOUSE_DEFAULT_ACCESS_MANAGEMENT: 1
    volumes:
      - ch-data:/var/lib/clickhouse
volumes:
  ch-data:
```

## Service Integrations

### Short URL Service → Kafka (Producer)
Java/Spring example (fits existing Maven/Java stack):
```java
// Producer config
@Bean
public ProducerFactory<String, ClickEvent> producerFactory() {
    Map<String, Object> props = new HashMap<>();
    props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaBootstrap);
    props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
    props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
    props.put(ProducerConfig.ACKS_CONFIG, "1");
    props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
    return new DefaultKafkaProducerFactory<>(props);
}

@Autowired private KafkaTemplate<String, ClickEvent> kafkaTemplate;

public void trackClick(ClickEvent evt) {
    kafkaTemplate.send("click_events", evt.getLinkId(), evt)
      .whenComplete((res, ex) -> {
          if (ex != null) log.warn("Failed to send click event {}", evt.getRequestId(), ex);
      });
}
```

`ClickEvent` payload (minimal):
```java
public record ClickEvent(
    String linkId,
    String ip,
    String userAgent,
    String country,
    String region,
    String city,
    String deviceType,
    String os,
    String browser,
    Instant timestamp,
    UUID requestId,
    String referer,
    String utmSource,
    String utmMedium,
    String utmCampaign
) {}
```

### Kafka → ClickHouse (Consumer Service)
Independent service (Spring Boot) consuming and batching inserts.

```java
@KafkaListener(topics = "click_events", groupId = "analytics-consumer")
public void onMessage(ClickEvent evt) {
    buffer.add(evt);
    if (buffer.size() >= BATCH_SIZE || flushDue()) flush();
}

void flush() {
    // Transform to rows and batch insert via ClickHouse JDBC/native driver
    jdbcTemplate.batchUpdate(
        "INSERT INTO events (event_time, link_id, request_id, ip, user_agent, country, region, city, device_type, os, browser, referer, utm_source, utm_medium, utm_campaign) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
        new BatchPreparedStatementSetter() { /* map buffer */ }
    );
    buffer.clear();
}
```

Consider using the ClickHouse native driver for higher throughput.

## Queries (Examples)

```sql
-- Time series clicks
SELECT toStartOfHour(event_time) AS hour, count() AS clicks
FROM events
WHERE link_id = 'abc123' AND event_time >= now() - INTERVAL 7 DAY
GROUP BY hour ORDER BY hour;

-- Geo distribution
SELECT country, count() AS clicks
FROM events WHERE link_id = 'abc123' AND event_time >= today()
GROUP BY country ORDER BY clicks DESC LIMIT 20;

-- Device split
SELECT device_type, count() FROM events
WHERE link_id = 'abc123' AND event_time >= now() - INTERVAL 30 DAY
GROUP BY device_type;
```

## Performance & Reliability
- Async publish in redirect path; never block user response.
- Batch inserts to ClickHouse (e.g., 1k–10k rows or 1s flush interval).
- Use topic partitions to scale consumers horizontally.
- Idempotent producer + retries; consumer uses at-least-once with batch dedupe by `request_id` if needed.
- Materialized views for hot aggregates; optional Redis cache with TTL 30–300s.

## Security & Privacy
- Pseudonymize IPs if needed: store `cityHash64(ip)` in an extra column; drop raw IP after N days.
- Validate and sanitize headers; user agent parsing should be robust.
- Restrict ClickHouse access (users/quotas/allow-list).

## Local Developer Workflow
1. Start infra: `docker-compose -f docker-compose.kafka.yml up -d && docker-compose -f docker-compose.clickhouse.yml up -d`
2. Create schema: run the SQL above against `http://localhost:8123` (UI or `clickhouse-client`).
3. Start services: Short URL app (producer) and Analytics Consumer.
4. Test: hit a short URL; verify events in Kafka UI and rows in ClickHouse.

## Task Breakdown (Checklist)
- [ ] Provision Kafka locally (and in staging/prod later)
- [ ] Create topic `click_events` with 6 partitions
- [ ] Provision ClickHouse and apply schema
- [ ] Add producer to Short URL service and emit `ClickEvent`
- [ ] Build Analytics Consumer service (batching, retries, metrics)
- [ ] Add materialized views for hourly/daily aggregates
- [ ] Implement Analytics API endpoints and optional Redis caching
- [ ] Add dashboards and alerts (lag, CH write errors, query latency)
- [ ] Define retention/TTL and PII policy
- [ ] CI/CD for consumer and API services

## Appendix
- Alternatives: Kafka Connect ClickHouse Sink (simpler path, fewer transforms).
- Optional: Add Flink/Spark for advanced enrichment before ClickHouse.
