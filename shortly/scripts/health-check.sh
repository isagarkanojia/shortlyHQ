#!/bin/bash

# URL Shortener Health Check Script
# This script provides detailed health monitoring for the application

set -e  # Exit on any error

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Function to print colored output
print_status() {
    echo -e "${BLUE}[HEALTH]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[HEALTHY]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[UNHEALTHY]${NC} $1"
}

print_info() {
    echo -e "${YELLOW}[INFO]${NC} $1"
}

# Configuration
BASE_URL="http://localhost:2000"
TIMEOUT=10

# Function to check HTTP endpoint
check_endpoint() {
    local name="$1"
    local url="$2"
    local expected_status="$3"
    
    print_status "Checking $name..."
    
    response=$(curl -s -w "%{http_code}" --max-time $TIMEOUT "$url" 2>/dev/null || echo "000")
    http_code="${response: -3}"
    body="${response%???}"
    
    if [ "$http_code" = "$expected_status" ]; then
        print_success "$name is healthy (HTTP $http_code)"
        return 0
    else
        print_error "$name is unhealthy (HTTP $http_code)"
        return 1
    fi
}

# Function to get detailed health information
get_health_info() {
    local endpoint="$1"
    local name="$2"
    
    print_info "Detailed $name information:"
    response=$(curl -s --max-time $TIMEOUT "$endpoint" 2>/dev/null || echo '{"error": "Connection failed"}')
    echo "$response" | jq . 2>/dev/null || echo "$response"
    echo ""
}

# Function to check Docker containers
check_containers() {
    print_status "Checking Docker containers..."
    
    if docker ps --format "table {{.Names}}\t{{.Status}}" | grep -q "shortly-app"; then
        app_status=$(docker ps --format "{{.Status}}" --filter "name=shortly-app")
        if echo "$app_status" | grep -q "Up"; then
            print_success "Application container is running: $app_status"
        else
            print_error "Application container is not running properly: $app_status"
        fi
    else
        print_error "Application container not found"
    fi
    
    if docker ps --format "table {{.Names}}\t{{.Status}}" | grep -q "cassandra"; then
        cassandra_status=$(docker ps --format "{{.Status}}" --filter "name=cassandra")
        if echo "$cassandra_status" | grep -q "Up"; then
            print_success "Cassandra container is running: $cassandra_status"
        else
            print_error "Cassandra container is not running properly: $cassandra_status"
        fi
    else
        print_error "Cassandra container not found"
    fi
    echo ""
}

# Function to check database connectivity
check_database() {
    print_status "Checking database connectivity..."
    
    if docker exec cassandra cqlsh -e "describe keyspaces" > /dev/null 2>&1; then
        print_success "Cassandra is accessible"
        
        # Check if our keyspace exists
        if docker exec cassandra cqlsh -e "describe keyspaces" | grep -q "urlshortener"; then
            print_success "urlshortener keyspace exists"
        else
            print_warning "urlshortener keyspace not found"
        fi
        
        # Check table
        if docker exec cassandra cqlsh -e "USE urlshortener; describe tables;" | grep -q "urls"; then
            print_success "urls table exists"
        else
            print_warning "urls table not found"
        fi
    else
        print_error "Cannot connect to Cassandra"
    fi
    echo ""
}

# Function to check system resources
check_resources() {
    print_status "Checking system resources..."
    
    # Check disk space
    disk_usage=$(df -h . | tail -1 | awk '{print $5}' | sed 's/%//')
    if [ "$disk_usage" -lt 80 ]; then
        print_success "Disk usage: ${disk_usage}%"
    else
        print_warning "Disk usage: ${disk_usage}% (high)"
    fi
    
    # Check memory
    if command -v free > /dev/null 2>&1; then
        memory_usage=$(free | grep Mem | awk '{printf "%.0f", $3/$2 * 100.0}')
        if [ "$memory_usage" -lt 80 ]; then
            print_success "Memory usage: ${memory_usage}%"
        else
            print_warning "Memory usage: ${memory_usage}% (high)"
        fi
    fi
    
    # Check Docker resources
    if docker system df > /dev/null 2>&1; then
        print_info "Docker disk usage:"
        docker system df
    fi
    echo ""
}

# Main health check function
main() {
    echo "🏥 URL Shortener Health Check"
    echo "=============================="
    echo ""
    
    # Check if jq is available
    if ! command -v jq > /dev/null 2>&1; then
        print_warning "jq is not installed. JSON output will not be formatted."
        print_info "Install jq with: brew install jq (macOS) or apt-get install jq (Ubuntu)"
        echo ""
    fi
    
    # Check containers
    check_containers
    
    # Check database
    check_database
    
    # Check system resources
    check_resources
    
    # Check application endpoints
    print_status "Checking application endpoints..."
    echo ""
    
    # Simple health check
    if check_endpoint "Simple Health Check" "$BASE_URL/health" "200"; then
        get_health_info "$BASE_URL/health" "Application Health"
    fi
    
    # Database health check
    if check_endpoint "Database Health Check" "$BASE_URL/health/db" "200"; then
        get_health_info "$BASE_URL/health/db" "Database Health"
    fi
    
    # Redis health check
    if check_endpoint "Redis Health Check" "$BASE_URL/health/redis" "200"; then
        get_health_info "$BASE_URL/health/redis" "Redis Health"
    fi
    
    # Comprehensive health check
    if check_endpoint "Comprehensive Health Check" "$BASE_URL/health/comprehensive" "200"; then
        get_health_info "$BASE_URL/health/comprehensive" "Comprehensive Health"
    fi
    
    # Test a simple API call
    print_status "Testing API functionality..."
    api_response=$(curl -s --max-time $TIMEOUT -X POST "$BASE_URL/api/url/shorten" \
        -H "Content-Type: application/json" \
        -d '{"originalUrl": "https://health-check.example.com"}' 2>/dev/null || echo '{"error": "API call failed"}')
    
    if echo "$api_response" | grep -q '"shortenedUrl"'; then
        print_success "API functionality is working"
    else
        print_error "API functionality test failed"
    fi
    echo ""
    
    # Summary
    echo "📋 Health Check Summary"
    echo "======================="
    echo "• Application: $BASE_URL"
    echo "• Health Endpoint: $BASE_URL/health"
    echo "• Database Health: $BASE_URL/health/db"
    echo "• Redis Health: $BASE_URL/health/redis"
    echo "• Comprehensive Health: $BASE_URL/health/comprehensive"
    echo "• API Endpoint: $BASE_URL/api/url/shorten"
    echo ""
    echo "💡 Tips:"
    echo "• Run this script regularly for monitoring"
    echo "• Check logs with: docker-compose logs -f"
    echo "• Restart with: docker-compose restart"
    echo "• Full restart: ./start.sh"
    echo "• Rebuild with: docker-compose build --no-cache"
}

# Handle command line arguments
case "${1:-}" in
    "simple")
        # Simple health check for monitoring systems
        if curl -s --max-time $TIMEOUT "$BASE_URL/health" | grep -q '"status":"UP"'; then
            echo "OK - Application is healthy"
            exit 0
        else
            echo "CRITICAL - Application is unhealthy"
            exit 2
        fi
        ;;
    "db")
        # Database health check
        if curl -s --max-time $TIMEOUT "$BASE_URL/health/db" | grep -q '"status":"UP"'; then
            echo "OK - Database is healthy"
            exit 0
        else
            echo "CRITICAL - Database is unhealthy"
            exit 2
        fi
        ;;
    "redis")
        # Redis health check
        if curl -s --max-time $TIMEOUT "$BASE_URL/health/redis" | grep -q '"status":"UP"'; then
            echo "OK - Redis is healthy"
            exit 0
        else
            echo "CRITICAL - Redis is unhealthy"
            exit 2
        fi
        ;;
    "comprehensive")
        # Comprehensive health check
        if curl -s --max-time $TIMEOUT "$BASE_URL/health/comprehensive" | grep -q '"status":"UP"'; then
            echo "OK - All systems are healthy"
            exit 0
        else
            echo "CRITICAL - Some systems are unhealthy"
            exit 2
        fi
        ;;
    "containers")
        # Container health check
        check_containers
        ;;
    "resources")
        # Resource health check
        check_resources
        ;;
    *)
        # Full health check
        main
        ;;
esac
