# URL Shortener with Cassandra

A modern, scalable URL shortener built with Spring Boot and Apache Cassandra.

## 🚀 Quick Start

### Prerequisites
- Docker & Docker Compose
- Java 17+ (for local development)
- Maven 3.9+
- `jq` (optional, for JSON formatting in scripts)

### Start the Application
```bash
# Clone and navigate to project
cd shortly

# Start everything with automated setup
./scripts/start.sh

# The script will:
# - Build and start containers
# - Wait for Cassandra to be ready
# - Set up database schema
# - Test health endpoints
# - Show you the status
```

### Test the Application
```bash
# Run comprehensive test suite
./scripts/test.sh

# Check health status
./scripts/health-check.sh
```

## 📋 Available Endpoints

| Endpoint | Purpose | Description |
|----------|---------|-------------|
| `GET /health` | Simple health check | Application status without database check |
| `GET /health/db` | Database health check | Application + Cassandra connectivity |
| `GET /health/redis` | Redis health check | Redis cache connectivity |
| `GET /health/comprehensive` | Comprehensive health check | All systems (app, DB, Redis) |
| `POST /api/url/shorten` | Shorten URL | Create short URL from long URL |
| `GET /{shortCode}` | Redirect | Redirect to original URL |
| `GET /api/url/info/{shortCode}` | URL info | Get URL information |

## 📁 Project Structure

```
shortly/
├── docs/                    # Documentation
│   ├── README.md           # Detailed documentation
│   └── HELP.md             # Spring Boot help
├── scripts/                # Automation scripts
│   ├── start.sh            # Startup script
│   ├── test.sh             # Test suite
│   └── health-check.sh     # Health monitoring
├── src/                    # Source code
│   ├── main/java/          # Java source
│   └── main/resources/     # Configuration
├── docker-compose.yml      # Docker services
├── Dockerfile             # Application container
└── setup-cassandra.sql    # Database schema
```

## 🧪 Testing

### Quick Tests
```bash
# Test health endpoints
curl http://localhost:2000/health | jq .
curl http://localhost:2000/health/db | jq .
curl http://localhost:2000/health/redis | jq .
curl http://localhost:2000/health/comprehensive | jq .

# Test URL shortening
curl -X POST http://localhost:2000/api/url/shorten \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "https://www.google.com"}'
```

### Comprehensive Testing
```bash
# Run full test suite
./scripts/test.sh

# Health monitoring
./scripts/health-check.sh
```

## 🔍 Monitoring

### Health Checks
- **Simple Health**: `GET /health` - Application status
- **Database Health**: `GET /health/db` - Database connectivity
- **Redis Health**: `GET /health/redis` - Redis cache connectivity
- **Comprehensive Health**: `GET /health/comprehensive` - All systems
- **Monitoring Script**: `./scripts/health-check.sh`

### Logs
```bash
# View application logs
docker-compose logs -f shortly-app

# View all logs
docker-compose logs -f
```

### Rebuilding
```bash
# Rebuild with no cache (recommended)
docker-compose build --no-cache
docker-compose up -d

# Or use the start script which includes no-cache
./scripts/start.sh
```

## 🛑 Stop the Application
```bash
# Stop containers
docker-compose down

# Stop and remove volumes
docker-compose down -v
```

## 📚 Documentation

- **[Complete Documentation](docs/README.md)** - Detailed setup, API, and deployment guide
- **[Database Access Guide](docs/DATABASE_ACCESS.md)** - How to access Cassandra and Redis
- **[Pending Issues](docs/PENDING_ISSUES.md)** - Current issues and TODO items
- **[Spring Boot Help](docs/HELP.md)** - Spring Boot specific documentation

## 🏗️ Technology Stack

- **Backend**: Spring Boot 3.5.5
- **Database**: Apache Cassandra 5.0
- **Cache**: Redis 7
- **Containerization**: Docker & Docker Compose
- **Language**: Java 17

## 📈 Features

- ✅ **Health Monitoring** - Application, database, and Redis health checks
- ✅ **URL Shortening** - Create short URLs from long URLs
- ✅ **Fast Redirects** - HTTP 302 redirects to original URLs
- ✅ **Database Integration** - Cassandra for scalability
- ✅ **Redis Caching** - Fast URL lookups with Redis cache
- ✅ **Docker Support** - Easy deployment with Docker Compose
- ✅ **Automated Testing** - Comprehensive test suite
- ✅ **Monitoring Scripts** - Health check and monitoring tools

## 🚀 Production Ready

This application includes:
- Health endpoints for monitoring
- Database connectivity checks
- Comprehensive error handling
- Docker containerization
- Automated testing
- Monitoring scripts

Perfect for production deployment with proper monitoring and health checks!