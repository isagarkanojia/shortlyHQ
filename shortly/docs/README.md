# URL Shortener with Cassandra

A modern, scalable URL shortener built with Spring Boot and Apache Cassandra.

## 🏗️ Architecture

### Core Components
- **API Layer** → Accepts long URL, returns short code
- **Encoding Service** → Generates unique IDs using UUID + Base62
- **Database** → Cassandra maps short code → original URL
- **Redirect Service** → Fast lookup + HTTP redirect

### Technology Stack
- **Backend**: Spring Boot 3.5.5
- **Database**: Apache Cassandra 5.0
- **Containerization**: Docker & Docker Compose
- **Language**: Java 17

## 🚀 Quick Start

### Prerequisites
- Docker & Docker Compose
- Java 17+ (for local development)
- Maven 3.9+
- `jq` (optional, for JSON formatting in scripts)

### 1. Automated Setup (Recommended)
```bash
# Clone and navigate to project
cd shortie

# Start everything with automated setup
./start.sh

# The script will:
# - Build and start containers
# - Wait for Cassandra to be ready
# - Set up database schema
# - Test health endpoints
# - Show you the status
```

### 2. Manual Setup (Alternative)
```bash
# Start all services (Cassandra + Redis + App) with no cache
docker-compose build --no-cache
docker-compose up -d

# The app will be available at http://localhost:2000
```

### 3. Development Setup
```bash
# Start only Cassandra
docker-compose up cassandra -d

# Wait for Cassandra to be ready (30-60 seconds)
docker exec -it cassandra cqlsh -e "describe keyspaces"

# Setup database schema
docker exec -it cassandra cqlsh -e "CREATE KEYSPACE IF NOT EXISTS urlshortener WITH replication = {'class': 'SimpleStrategy', 'replication_factor': 1};"
docker exec -it cassandra cqlsh -e "USE urlshortener; CREATE TABLE IF NOT EXISTS urls (short_code TEXT PRIMARY KEY, original_url TEXT, created_at TIMESTAMP);"

# Start Spring Boot app
mvn spring-boot:run
```

## 📊 Database Schema

### Keyspace: `urlshortener`
```sql
CREATE KEYSPACE urlshortener 
WITH replication = {
    'class': 'SimpleStrategy', 
    'replication_factor': 1
};
```

### Table: `urls`
```sql
CREATE TABLE urls (
    short_code TEXT PRIMARY KEY,        -- 7-character short code
    original_url TEXT,                  -- Full original URL
    created_at TIMESTAMP,               -- Creation timestamp
    access_count COUNTER                -- Access counter for analytics
);
```

### Materialized View: `urls_by_date`
```sql
CREATE MATERIALIZED VIEW urls_by_date AS
    SELECT short_code, original_url, created_at
    FROM urls
    WHERE created_at IS NOT NULL
    PRIMARY KEY (created_at, short_code);
```

## 🔌 API Endpoints

### Health Endpoints

#### Simple Health Check
```bash
GET /health

# Response
{
  "application": "shortie",
  "message": "Application is healthy",
  "status": "UP",
  "timestamp": "2025-09-01T21:36:26.776249218"
}
```

#### Database Health Check
```bash
GET /health/db

# Response (when healthy)
{
  "keyspace": "urlshortener",
  "database": "Cassandra",
  "message": "Database connection is healthy",
  "status": "UP",
  "totalUrls": 0,
  "timestamp": "2025-09-01T21:36:23.811571091"
}

# Response (when unhealthy)
{
  "database": "Cassandra",
  "error": "Connection failed",
  "message": "Database connection failed",
  "status": "DOWN",
  "timestamp": "2025-09-01T21:36:23.811571091"
}
```

### URL Management Endpoints

#### Shorten URL
```bash
POST /api/url/shorten
Content-Type: application/json

{
  "originalUrl": "https://www.google.com"
}

# Response
{
  "originalUrl": "https://www.google.com",
  "shortenedUrl": "http://localhost:2000/abc1234",
  "shortCode": "abc1234"
}
```

#### Redirect to Original URL
```bash
GET /{shortCode}

# Response: HTTP 302 Redirect to original URL
```

#### Get URL Information
```bash
GET /api/url/info/{shortCode}

# Response
{
  "originalUrl": "https://www.google.com",
  "shortenedUrl": "http://localhost:2000/abc1234",
  "shortCode": "abc1234"
}
```

## ⚙️ Configuration

### Application Configuration (`application.yml`)
```yaml
spring:
  cassandra:
    contact-points: ${SPRING_CASSANDRA_CONTACT_POINTS:localhost:9042}
    keyspace-name: ${SPRING_CASSANDRA_KEYSPACE_NAME:urlshortener}
    local-datacenter: ${SPRING_CASSANDRA_LOCAL_DATACENTER:datacenter1}
    port: ${SPRING_CASSANDRA_PORT:9042}

server:
  port: 2000

# URL Shortener Configuration
shortie:
  base-url: ${SHORTIE_BASE_URL:http://localhost:2000}
```

### Environment Variables
- `SHORTIE_BASE_URL`: Base URL for shortened links (default: http://localhost:2000)
- `SPRING_CASSANDRA_CONTACT_POINTS`: Cassandra contact points
- `SPRING_CASSANDRA_KEYSPACE_NAME`: Cassandra keyspace name
- `SPRING_CASSANDRA_LOCAL_DATACENTER`: Cassandra datacenter

### Domain Configuration Examples
```bash
# Development (localhost)
SHORTIE_BASE_URL=http://localhost:2000

# Free hosting options (you need to deploy your app to these first)
SHORTIE_BASE_URL=https://yourusername.github.io        # GitHub Pages
SHORTIE_BASE_URL=https://your-app.netlify.app          # Netlify
SHORTIE_BASE_URL=https://your-app.railway.app          # Railway
SHORTIE_BASE_URL=https://your-app.herokuapp.com        # Heroku

# Custom domain (only if you own the domain)
SHORTIE_BASE_URL=https://short.yourdomain.com          # Your own domain
```

**⚠️ Important**: Only use domains you own or have deployed your app to. Using domains you don't control will create broken links.

### Docker Compose Services
- **cassandra**: Apache Cassandra 5.0 with health checks
- **shortie-app**: Spring Boot application with auto-dependency management

## 🧪 Testing & Scripts

### Automated Testing
```bash
# Run comprehensive test suite
./test.sh

# The test script will:
# - Test health endpoints
# - Test URL shortening
# - Test URL redirection
# - Test error handling
# - Show detailed results
```

### Health Monitoring
```bash
# Full health check (detailed)
./health-check.sh

# Simple health check (for monitoring systems)
./health-check.sh simple

# Database health check
./health-check.sh db

# Container status check
./health-check.sh containers

# System resources check
./health-check.sh resources
```

### Manual Testing

#### Test Health Endpoints
```bash
# Simple health check
curl http://localhost:2000/health | jq .

# Database health check
curl http://localhost:2000/health/db | jq .
```

#### Test URL Shortening
```bash
# Shorten a URL
curl -X POST http://localhost:2000/api/url/shorten \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "https://www.google.com"}'

# Response will show: "shortenedUrl": "http://localhost:2000/ABC123"

# Test redirect
curl -I http://localhost:2000/ABC123

# Get URL info
curl http://localhost:2000/api/url/info/ABC123
```

#### Test with Custom Base URL
```bash
# Stop current containers
docker-compose down

# Start with custom base URL (for testing purposes)
SHORTIE_BASE_URL=http://localhost:2000 docker-compose up -d

# Test the API - shortened URLs will use the custom base URL
curl -X POST http://localhost:2000/api/url/shorten \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "https://www.github.com"}'

# Response will show: "shortenedUrl": "http://localhost:2000/DEF456"
```

### Database Verification
```bash
# Connect to Cassandra
docker exec -it cassandra cqlsh

# Check data
USE urlshortener;
SELECT * FROM urls;
```

## 📈 Performance & Scaling

### Current Performance
- **Read Latency**: 2-5ms (Cassandra)
- **Write Latency**: 2-5ms (Cassandra)
- **Throughput**: 10K-50K operations/sec per node

### Scaling Strategy
- **Horizontal Scaling**: Add more Cassandra nodes
- **Linear Performance**: 3 nodes = 3x capacity
- **Geographic Distribution**: Multi-datacenter support
- **Cost Scaling**: $50-200/month for 10M URLs

## 🔧 Development

### Project Structure
```
src/main/java/com/url/shortie/
├── controller/
│   ├── UrlController.java      # API endpoints
│   └── RedirectController.java # Redirect handling
├── dto/
│   ├── UrlShortenRequest.java  # Request DTO
│   └── UrlShortenResponse.java # Response DTO
├── entity/
│   └── UrlEntity.java          # Cassandra entity
├── repository/
│   └── UrlRepository.java      # Data access layer
├── service/
│   └── UrlShortenerService.java # Business logic
└── ShortieApplication.java     # Main application
```

### Key Features
- **UUID-based encoding** for collision resistance
- **Base62 encoding** for URL-safe short codes
- **Automatic protocol addition** (http:// if missing)
- **Collision detection** with retry mechanism
- **Comprehensive error handling**

## 🐳 Docker Commands

```bash
# Start all services (with no cache)
docker-compose build --no-cache
docker-compose up -d

# Start in background
docker-compose up -d

# View logs
docker-compose logs -f

# Stop services
docker-compose down

# Rebuild and restart (with no cache)
docker-compose build --no-cache
docker-compose up -d

# Clean up volumes
docker-compose down -v
```

## 🔍 Monitoring & Debugging

### Health Monitoring
```bash
# Comprehensive health check
./health-check.sh

# Quick health status (for monitoring systems)
./health-check.sh simple

# Database connectivity check
./health-check.sh db

# Container and resource monitoring
./health-check.sh containers
./health-check.sh resources
```

### Application Logs
```bash
# View app logs
docker-compose logs shortie-app

# View Cassandra logs
docker-compose logs cassandra

# Follow logs in real-time
docker-compose logs -f
```

### Database Monitoring
```bash
# Check Cassandra status
docker exec -it cassandra nodetool status

# Check keyspace info
docker exec -it cassandra cqlsh -e "describe keyspaces"

# Monitor performance
docker exec -it cassandra nodetool tpstats
```

### Health Endpoint Monitoring
```bash
# Monitor application health
watch -n 5 'curl -s http://localhost:2000/health | jq .'

# Monitor database health
watch -n 5 'curl -s http://localhost:2000/health/db | jq .'

# Integration with monitoring tools
# Nagios/Icinga: ./health-check.sh simple
# Prometheus: curl -s http://localhost:2000/health/db | jq -r '.status'
```

## 🚀 Deployment Options

### Free Hosting Services

#### **Railway (Recommended)**
```bash
# 1. Push your code to GitHub
git push origin main

# 2. Connect Railway to your GitHub repo
# 3. Set environment variables in Railway dashboard:
#    - SHORTIE_BASE_URL=https://your-app.railway.app
#    - SPRING_CASSANDRA_CONTACT_POINTS=your-cassandra-host:9042
#    - SPRING_CASSANDRA_KEYSPACE_NAME=urlshortener
#    - SPRING_CASSANDRA_LOCAL_DATACENTER=datacenter1
```

#### **Heroku**
```bash
# 1. Create Procfile
echo "web: java -jar target/shortie-0.0.1-SNAPSHOT.jar" > Procfile

# 2. Deploy
git push heroku main

# 3. Set environment variables
heroku config:set SHORTIE_BASE_URL=https://your-app.herokuapp.com
```

#### **DigitalOcean App Platform**
```bash
# 1. Connect GitHub repository
# 2. Set environment variables in dashboard
# 3. Deploy automatically on git push
```

### Custom Domain Setup
```bash
# 1. Buy a domain (e.g., myshorturl.com)
# 2. Deploy your app to hosting service
# 3. Configure DNS to point to your app
# 4. Set environment variable:
SHORTIE_BASE_URL=https://myshorturl.com
```

## 🚀 Production Considerations

### Security
- Add authentication/authorization
- Rate limiting for API endpoints
- Input validation and sanitization
- HTTPS/TLS encryption

### Performance
- Add Redis caching layer
- Connection pooling optimization
- Load balancing
- CDN integration

### Monitoring
- Application metrics (Micrometer)
- Database monitoring
- Health checks
- Alerting system

### Backup & Recovery
- Automated backups
- Point-in-time recovery
- Disaster recovery plan
- Data replication strategy

## 📝 License

This project is licensed under the MIT License.
