# Scripts Documentation

This document describes the automation scripts available in the `scripts/` directory.

## Available Scripts

### 1. start.sh - Application Startup Script

**Purpose**: Automated startup script that sets up the database and starts the application.

**Usage**:
```bash
./scripts/start.sh
```

**What it does**:
- Stops any existing containers
- Builds and starts Docker containers
- Waits for Cassandra to be ready
- Sets up database schema (keyspace and table)
- Tests health endpoints
- Shows application status

**Features**:
- ✅ Colored output for better readability
- ✅ Error handling with exit codes
- ✅ Automatic retry logic
- ✅ Health endpoint verification
- ✅ Database schema setup

**Output Example**:
```
🚀 Starting URL Shortener Application...
[INFO] Stopping any existing containers...
[INFO] Building and starting containers...
[SUCCESS] Cassandra is ready!
[SUCCESS] Database schema created successfully!
[SUCCESS] Application is ready!
[SUCCESS] Simple health check: ✅ PASSED
[SUCCESS] Database health check: ✅ PASSED

🎉 URL Shortener is ready!

📋 Available endpoints:
  • Application: http://localhost:2000
  • Health Check: http://localhost:2000/health
  • Database Health: http://localhost:2000/health/db
  • API Documentation: See README.md

🧪 Run tests: ./scripts/test.sh
📊 View logs: docker-compose logs -f
🛑 Stop: docker-compose down
```

---

### 2. test.sh - Comprehensive Test Suite

**Purpose**: Automated test suite that validates all application functionality.

**Usage**:
```bash
./scripts/test.sh
```

**What it tests**:
- Simple health check endpoint
- Database health check endpoint
- URL shortening functionality
- URL information retrieval
- URL redirection
- Invalid input handling
- Database connectivity

**Features**:
- ✅ Comprehensive test coverage
- ✅ Detailed test results
- ✅ Pass/fail counters
- ✅ Error reporting
- ✅ JSON response validation

**Output Example**:
```
🧪 Starting URL Shortener Tests...

[TEST] Checking if application is running...
[INFO] Application is running. Starting tests...

[TEST] Testing: Simple Health Check
[PASS] Simple Health Check

[TEST] Testing: Database Health Check
[PASS] Database Health Check

[TEST] Testing: URL Shortening
[PASS] URL Shortening
[INFO] Created short code: ABC1234

[TEST] Testing: URL Information
[PASS] URL Information

[TEST] Testing: URL Redirect
[PASS] URL Redirect (HTTP 302)

[TEST] Testing: Invalid Short Code
[PASS] Invalid Short Code

[TEST] Testing: Invalid URL Shortening
[PASS] Invalid URL Handling

[TEST] Testing: Database Connectivity
[PASS] Database Connectivity

📊 Test Results:
  ✅ Passed: 8
  ❌ Failed: 0
  📈 Total: 8

🎉 All tests passed!
```

---

### 3. health-check.sh - Health Monitoring Script

**Purpose**: Comprehensive health monitoring script with multiple modes.

**Usage**:
```bash
# Full health check (detailed)
./scripts/health-check.sh

# Simple health check (for monitoring systems)
./scripts/health-check.sh simple

# Database health check
./scripts/health-check.sh db

# Container status check
./scripts/health-check.sh containers

# System resources check
./scripts/health-check.sh resources
```

**Modes**:

#### Full Health Check (default)
- Checks Docker containers
- Verifies database connectivity
- Tests system resources
- Validates application endpoints
- Tests API functionality

#### Simple Health Check (`simple`)
- Quick application health check
- Returns exit codes for monitoring systems
- Suitable for cron jobs and monitoring tools

#### Database Health Check (`db`)
- Database connectivity verification
- Returns exit codes for monitoring systems

#### Container Check (`containers`)
- Docker container status
- Container health information

#### Resources Check (`resources`)
- Disk usage monitoring
- Memory usage monitoring
- Docker resource usage

**Features**:
- ✅ Multiple monitoring modes
- ✅ Exit codes for automation
- ✅ Detailed system information
- ✅ JSON formatted output
- ✅ Resource monitoring
- ✅ Container health checks

**Output Example**:
```
🏥 URL Shortener Health Check
==============================

[HEALTH] Checking Docker containers...
[HEALTHY] Application container is running: Up 2 hours
[HEALTHY] Cassandra container is running: Up 2 hours

[HEALTH] Checking database connectivity...
[HEALTHY] Cassandra is accessible
[HEALTHY] urlshortener keyspace exists
[HEALTHY] urls table exists

[HEALTH] Checking system resources...
[HEALTHY] Disk usage: 45%
[HEALTHY] Memory usage: 62%

[HEALTH] Checking application endpoints...

[HEALTH] Checking Simple Health Check...
[HEALTHY] Simple Health Check is healthy (HTTP 200)

[INFO] Detailed Application Health information:
{
  "application": "shortie",
  "message": "Application is healthy",
  "status": "UP",
  "timestamp": "2025-09-01T21:36:26.776249218"
}

[HEALTH] Checking Database Health Check...
[HEALTHY] Database Health Check is healthy (HTTP 200)

[INFO] Detailed Database Health information:
{
  "keyspace": "urlshortener",
  "database": "Cassandra",
  "message": "Database connection is healthy",
  "status": "UP",
  "totalUrls": 5,
  "timestamp": "2025-09-01T21:36:23.811571091"
}

[HEALTH] Testing API functionality...
[HEALTHY] API functionality is working

📋 Health Check Summary
=======================
• Application: http://localhost:2000
• Health Endpoint: http://localhost:2000/health
• Database Health: http://localhost:2000/health/db
• API Endpoint: http://localhost:2000/api/url/shorten

💡 Tips:
• Run this script regularly for monitoring
• Check logs with: docker-compose logs -f
• Restart with: docker-compose restart
• Full restart: ./scripts/start.sh
```

---

## Script Integration

### Monitoring System Integration

#### Nagios/Icinga
```bash
# Add to monitoring configuration
define command {
    command_name    check_urlshortener_health
    command_line    /path/to/scripts/health-check.sh simple
}

define service {
    use                 generic-service
    host_name           urlshortener-server
    service_description URL Shortener Health
    check_command       check_urlshortener_health
}
```

#### Prometheus
```bash
# Use in Prometheus configuration
- job_name: 'urlshortener-health'
  static_configs:
  - targets: ['localhost:2000']
  metrics_path: /health/db
  scrape_interval: 30s
```

#### Cron Jobs
```bash
# Add to crontab for regular health checks
*/5 * * * * /path/to/scripts/health-check.sh simple
0 */6 * * * /path/to/scripts/test.sh
```

### CI/CD Integration

#### GitHub Actions
```yaml
name: Health Check
on: [push, pull_request]

jobs:
  health-check:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v2
    - name: Run Health Check
      run: ./scripts/health-check.sh simple
    - name: Run Tests
      run: ./scripts/test.sh
```

#### Jenkins Pipeline
```groovy
pipeline {
    agent any
    stages {
        stage('Health Check') {
            steps {
                sh './scripts/health-check.sh simple'
            }
        }
        stage('Test') {
            steps {
                sh './scripts/test.sh'
            }
        }
    }
}
```

---

## Script Dependencies

### Required Tools
- `curl` - HTTP requests
- `docker` - Container management
- `docker-compose` - Multi-container orchestration

### Optional Tools
- `jq` - JSON formatting (recommended)
- `watch` - Real-time monitoring

### Installation

#### macOS
```bash
# Install jq
brew install jq

# Docker Desktop (includes docker-compose)
# Download from: https://www.docker.com/products/docker-desktop
```

#### Ubuntu/Debian
```bash
# Install dependencies
sudo apt-get update
sudo apt-get install -y curl jq docker.io docker-compose

# Add user to docker group
sudo usermod -aG docker $USER
```

#### CentOS/RHEL
```bash
# Install dependencies
sudo yum install -y curl jq docker docker-compose

# Start and enable Docker
sudo systemctl start docker
sudo systemctl enable docker

# Add user to docker group
sudo usermod -aG docker $USER
```

---

## Troubleshooting Scripts

### Common Issues

1. **Permission Denied**:
```bash
# Make scripts executable
chmod +x scripts/*.sh
```

2. **Docker Not Running**:
```bash
# Start Docker service
sudo systemctl start docker  # Linux
# Or start Docker Desktop on macOS/Windows
```

3. **jq Not Found**:
```bash
# Install jq or run without JSON formatting
# Scripts will work without jq but output won't be formatted
```

4. **Port Already in Use**:
```bash
# Stop existing containers
docker-compose down

# Or change port in docker-compose.yml
```

### Script Debugging

1. **Enable Debug Mode**:
```bash
# Add debug output to scripts
set -x  # Add this line to any script for debug output
```

2. **Check Script Logs**:
```bash
# Run with verbose output
bash -x ./scripts/start.sh
```

3. **Test Individual Components**:
```bash
# Test health endpoints manually
curl -v http://localhost:2000/health
curl -v http://localhost:2000/health/db
```

---

## Customization

### Environment Variables
Scripts respect these environment variables:
- `BASE_URL` - Override default URL (default: http://localhost:2000)
- `TIMEOUT` - HTTP timeout in seconds (default: 10)

### Custom Configuration
You can modify scripts to:
- Change health check intervals
- Add custom health checks
- Modify output formatting
- Add custom monitoring logic

### Example Customization
```bash
# Custom health check with different timeout
export TIMEOUT=30
./scripts/health-check.sh

# Custom base URL
export BASE_URL=https://your-domain.com
./scripts/test.sh
```
