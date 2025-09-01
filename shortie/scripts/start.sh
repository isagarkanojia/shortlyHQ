#!/bin/bash

# URL Shortener Startup Script
# This script sets up the database and starts the application

set -e  # Exit on any error

echo "🚀 Starting URL Shortener Application..."

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Function to print colored output
print_status() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# Check if Docker is running
if ! docker info > /dev/null 2>&1; then
    print_error "Docker is not running. Please start Docker and try again."
    exit 1
fi

# Stop any existing containers
print_status "Stopping any existing containers..."
docker-compose down --remove-orphans > /dev/null 2>&1 || true

# Build and start containers
print_status "Building and starting containers..."
docker-compose build --no-cache
docker-compose up -d

# Wait for Cassandra to be ready
print_status "Waiting for Cassandra to be ready..."
max_attempts=30
attempt=1

while [ $attempt -le $max_attempts ]; do
    if docker exec cassandra cqlsh -e "describe keyspaces" > /dev/null 2>&1; then
        print_success "Cassandra is ready!"
        break
    fi
    
    if [ $attempt -eq $max_attempts ]; then
        print_error "Cassandra failed to start within expected time"
        exit 1
    fi
    
    print_status "Waiting for Cassandra... (attempt $attempt/$max_attempts)"
    sleep 2
    attempt=$((attempt + 1))
done

# Setup database schema
print_status "Setting up database schema..."

# Create keyspace
docker exec cassandra cqlsh -e "CREATE KEYSPACE IF NOT EXISTS urlshortener WITH replication = {'class': 'SimpleStrategy', 'replication_factor': 1};" > /dev/null 2>&1

# Create table
docker exec cassandra cqlsh -e "USE urlshortener; CREATE TABLE IF NOT EXISTS urls (short_code TEXT PRIMARY KEY, original_url TEXT, created_at TIMESTAMP);" > /dev/null 2>&1

print_success "Database schema created successfully!"

# Wait for application to be ready
print_status "Waiting for application to start..."
max_attempts=30
attempt=1

while [ $attempt -le $max_attempts ]; do
    if curl -s http://localhost:2000/health > /dev/null 2>&1; then
        print_success "Application is ready!"
        break
    fi
    
    if [ $attempt -eq $max_attempts ]; then
        print_error "Application failed to start within expected time"
        print_status "Checking application logs..."
        docker-compose logs shortie-app --tail 20
        exit 1
    fi
    
    print_status "Waiting for application... (attempt $attempt/$max_attempts)"
    sleep 2
    attempt=$((attempt + 1))
done

# Test health endpoints
print_status "Testing health endpoints..."

# Test simple health check
if curl -s http://localhost:2000/health | grep -q '"status":"UP"'; then
    print_success "Simple health check: ✅ PASSED"
else
    print_error "Simple health check: ❌ FAILED"
fi

# Test database health check
if curl -s http://localhost:2000/health/db | grep -q '"status":"UP"'; then
    print_success "Database health check: ✅ PASSED"
else
    print_error "Database health check: ❌ FAILED"
fi

# Test Redis health check
if curl -s http://localhost:2000/health/redis | grep -q '"status":"UP"'; then
    print_success "Redis health check: ✅ PASSED"
else
    print_error "Redis health check: ❌ FAILED"
fi

# Test comprehensive health check
if curl -s http://localhost:2000/health/comprehensive | grep -q '"status":"UP"'; then
    print_success "Comprehensive health check: ✅ PASSED"
else
    print_error "Comprehensive health check: ❌ FAILED"
fi

echo ""
print_success "🎉 URL Shortener is ready!"
echo ""
echo "📋 Available endpoints:"
echo "  • Application: http://localhost:2000"
echo "  • Health Check: http://localhost:2000/health"
echo "  • Database Health: http://localhost:2000/health/db"
echo "  • Redis Health: http://localhost:2000/health/redis"
echo "  • Comprehensive Health: http://localhost:2000/health/comprehensive"
echo "  • API Documentation: See README.md"
echo ""
echo "🧪 Run tests: ./test.sh"
echo "📊 View logs: docker-compose logs -f"
echo "🛑 Stop: docker-compose down"
echo "🔄 Rebuild: docker-compose build --no-cache"
echo ""
