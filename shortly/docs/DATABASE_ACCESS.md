# Database & Redis Client Access Guide

## 🗄️ **Cassandra Database Access**

### **1. Command Line Access (cqlsh)**
```bash
# Access Cassandra shell
docker exec -it cassandra cqlsh

# Or with specific keyspace
docker exec -it cassandra cqlsh -k urlshortener
```

### **2. Basic CQL Commands**
```sql
-- Show keyspaces
DESCRIBE KEYSPACES;

-- Use keyspace
USE urlshortener;

-- Show tables
DESCRIBE TABLES;

-- Show table structure
DESCRIBE TABLE urls;

-- Query data
SELECT * FROM urls;

-- Count records
SELECT COUNT(*) FROM urls;

-- Query specific record
SELECT * FROM urls WHERE short_code = 'YOUR_SHORT_CODE';

-- Insert test data
INSERT INTO urls (short_code, original_url, created_at) 
VALUES ('TEST123', 'https://www.example.com', toTimestamp(now()));

-- Delete record
DELETE FROM urls WHERE short_code = 'TEST123';
```

### **3. Cassandra Web UI (Optional)**
```bash
# Install Cassandra Web UI (if needed)
# This would require additional setup
```

## 🔴 **Redis Cache Access**

### **1. Command Line Access (redis-cli)**
```bash
# Access Redis shell
docker exec -it redis redis-cli

# Or with specific database
docker exec -it redis redis-cli -n 0
```

### **2. Basic Redis Commands**
```bash
# List all keys
KEYS *

# Get specific key
GET "urls::YOUR_SHORT_CODE"

# Check TTL (time to live)
TTL "urls::YOUR_SHORT_CODE"

# Set key with TTL
SET "test:key" "test:value" EX 3600

# Delete key
DEL "urls::YOUR_SHORT_CODE"

# Clear all data
FLUSHALL

# Get key type
TYPE "urls::YOUR_SHORT_CODE"

# Get all keys matching pattern
KEYS "urls::*"

# Get key info
INFO keyspace
```

### **3. Redis Monitoring Commands**
```bash
# Monitor real-time commands
MONITOR

# Get Redis info
INFO

# Get memory usage
INFO memory

# Get statistics
INFO stats

# Get client connections
CLIENT LIST
```

## 🖥️ **GUI Clients (Recommended)**

### **1. Cassandra GUI Clients**

#### **DataStax DevCenter (Free)**
- Download: https://www.datastax.com/devcenter
- Connection: `localhost:9042`
- Keyspace: `urlshortener`

#### **DBeaver (Free)**
- Download: https://dbeaver.io/
- Add Cassandra driver
- Connection: `localhost:9042`

#### **Cassandra Studio (Free)**
- Download: https://github.com/instaclustr/cassandra-studio
- Web-based interface

### **2. Redis GUI Clients**

#### **RedisInsight (Free - Recommended)**
- Download: https://redis.com/redis-enterprise/redis-insight/
- Connection: `localhost:6379`
- Features: Visual data browser, command interface, monitoring

#### **Redis Desktop Manager (Free)**
- Download: https://github.com/uglide/RedisDesktopManager
- Connection: `localhost:6379`

#### **Medis (Mac)**
- Download: https://getmedis.com/
- Mac-specific Redis client

#### **Redis Commander (Web-based)**
```bash
# Run Redis Commander in Docker
docker run --rm -it --link redis:redis -p 8081:8081 rediscommander/redis-commander:latest --redis-host redis
# Access at: http://localhost:8081
```

## 🔍 **Debugging & Monitoring**

### **1. Application Logs**
```bash
# View application logs
docker-compose logs -f shortie-app

# View specific service logs
docker-compose logs -f cassandra
docker-compose logs -f redis
```

### **2. Database Monitoring**
```bash
# Check Cassandra status
docker exec -it cassandra nodetool status

# Check Redis status
docker exec -it redis redis-cli ping

# Monitor Redis commands
docker exec -it redis redis-cli monitor
```

### **3. Health Check Endpoints**
```bash
# Application health
curl http://localhost:2000/health

# Database health
curl http://localhost:2000/health/db

# Redis health
curl http://localhost:2000/health/redis

# Comprehensive health
curl http://localhost:2000/health/comprehensive
```

## 📊 **Data Inspection**

### **1. Check Current Data**
```bash
# Check Cassandra data
docker exec -it cassandra cqlsh -e "USE urlshortener; SELECT COUNT(*) FROM urls;"

# Check Redis cache
docker exec -it redis redis-cli KEYS "*"

# Check specific cache entry
docker exec -it redis redis-cli GET "urls::YOUR_SHORT_CODE"
```

### **2. Performance Monitoring**
```bash
# Check Redis memory usage
docker exec -it redis redis-cli INFO memory

# Check Cassandra metrics
docker exec -it cassandra nodetool cfstats urlshortener.urls
```

## 🛠️ **Development Tools**

### **1. Database Schema Management**
```bash
# View current schema
docker exec -it cassandra cqlsh -e "DESCRIBE KEYSPACE urlshortener;"

# Create test data
docker exec -it cassandra cqlsh -e "USE urlshortener; INSERT INTO urls (short_code, original_url, created_at) VALUES ('TEST123', 'https://www.example.com', toTimestamp(now()));"
```

### **2. Cache Management**
```bash
# Clear all cache
docker exec -it redis redis-cli FLUSHALL

# Clear specific pattern
docker exec -it redis redis-cli --scan --pattern "urls::*" | xargs docker exec -it redis redis-cli DEL

# Set test cache entry
docker exec -it redis redis-cli SET "test:key" "test:value" EX 60
```

## 📝 **Quick Reference**

### **Common Commands**
```bash
# Access Cassandra
docker exec -it cassandra cqlsh

# Access Redis
docker exec -it redis redis-cli

# View logs
docker-compose logs -f

# Check health
curl http://localhost:2000/health/comprehensive

# Clear cache
docker exec -it redis redis-cli FLUSHALL
```

### **Connection Details**
- **Cassandra**: `localhost:9042`
- **Redis**: `localhost:6379`
- **Application**: `localhost:2000`
- **Keyspace**: `urlshortener`
- **Table**: `urls`
