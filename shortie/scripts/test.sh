#!/bin/bash

# URL Shortener Test Script
# This script tests all endpoints including health checks

set -e  # Exit on any error

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Function to print colored output
print_status() {
    echo -e "${BLUE}[TEST]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[PASS]${NC} $1"
}

print_error() {
    echo -e "${RED}[FAIL]${NC} $1"
}

print_info() {
    echo -e "${YELLOW}[INFO]${NC} $1"
}

# Test counter
TESTS_PASSED=0
TESTS_FAILED=0

# Function to run a test
run_test() {
    local test_name="$1"
    local test_command="$2"
    local expected_status="$3"
    
    print_status "Testing: $test_name"
    
    if eval "$test_command" > /dev/null 2>&1; then
        print_success "$test_name"
        TESTS_PASSED=$((TESTS_PASSED + 1))
        return 0
    else
        print_error "$test_name"
        TESTS_FAILED=$((TESTS_FAILED + 1))
        return 1
    fi
}

# Function to test HTTP endpoint
test_endpoint() {
    local test_name="$1"
    local url="$2"
    local expected_status="$3"
    local expected_content="$4"
    
    print_status "Testing: $test_name"
    
    response=$(curl -s -w "%{http_code}" "$url")
    http_code="${response: -3}"
    body="${response%???}"
    
    if [ "$http_code" = "$expected_status" ]; then
        if [ -n "$expected_content" ] && echo "$body" | grep -q "$expected_content"; then
            print_success "$test_name (HTTP $http_code)"
            TESTS_PASSED=$((TESTS_PASSED + 1))
        elif [ -z "$expected_content" ]; then
            print_success "$test_name (HTTP $http_code)"
            TESTS_PASSED=$((TESTS_PASSED + 1))
        else
            print_error "$test_name (HTTP $http_code, but content doesn't match)"
            TESTS_FAILED=$((TESTS_FAILED + 1))
        fi
    else
        print_error "$test_name (Expected HTTP $expected_status, got $http_code)"
        TESTS_FAILED=$((TESTS_FAILED + 1))
    fi
}

echo "🧪 Starting URL Shortener Tests..."
echo ""

# Check if application is running
print_status "Checking if application is running..."
if ! curl -s http://localhost:2000/health > /dev/null 2>&1; then
    print_error "Application is not running. Please run ./start.sh first."
    exit 1
fi

print_info "Application is running. Starting tests..."
echo ""

# Test 1: Simple Health Check
test_endpoint "Simple Health Check" "http://localhost:2000/health" "200" '"status":"UP"'

# Test 2: Database Health Check
test_endpoint "Database Health Check" "http://localhost:2000/health/db" "200" '"status":"UP"'

# Test 3: Redis Health Check
test_endpoint "Redis Health Check" "http://localhost:2000/health/redis" "200" '"status":"UP"'

# Test 4: Comprehensive Health Check
test_endpoint "Comprehensive Health Check" "http://localhost:2000/health/comprehensive" "200" '"status":"UP"'

# Test 5: URL Shortening
print_status "Testing: URL Shortening"
shorten_response=$(curl -s -X POST http://localhost:2000/api/url/shorten \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "https://www.google.com"}')

if echo "$shorten_response" | grep -q '"shortenedUrl"'; then
    print_success "URL Shortening"
    TESTS_PASSED=$((TESTS_PASSED + 1))
    
    # Extract short code for next test
    short_code=$(echo "$shorten_response" | grep -o '"shortCode":"[^"]*"' | cut -d'"' -f4)
    print_info "Created short code: $short_code"
else
    print_error "URL Shortening"
    TESTS_FAILED=$((TESTS_FAILED + 1))
fi

# Test 6: URL Information - REMOVED (API not available)
print_info "URL Information: ⏭️  SKIPPED (API removed)"

# Test 7: Redirect (test with a known short code or create one)
print_status "Testing: URL Redirect"
# Create a test URL first
test_shorten=$(curl -s -X POST http://localhost:2000/api/url/shorten \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "https://www.github.com"}')

if echo "$test_shorten" | grep -q '"shortenedUrl"'; then
    test_short_code=$(echo "$test_shorten" | grep -o '"shortCode":"[^"]*"' | cut -d'"' -f4)
    
    # Test redirect (should return 302)
    redirect_response=$(curl -s -w "%{http_code}" -o /dev/null "http://localhost:2000/$test_short_code")
    if [ "$redirect_response" = "302" ]; then
        print_success "URL Redirect (HTTP 302)"
        TESTS_PASSED=$((TESTS_PASSED + 1))
    else
        print_error "URL Redirect (Expected HTTP 302, got $redirect_response)"
        TESTS_FAILED=$((TESTS_FAILED + 1))
    fi
else
    print_error "URL Redirect (Could not create test URL)"
    TESTS_FAILED=$((TESTS_FAILED + 1))
fi

# Test 8: Invalid Short Code
test_endpoint "Invalid Short Code" "http://localhost:2000/api/url/info/invalid123" "404" ""

# Test 9: Invalid URL Shortening
print_status "Testing: Invalid URL Shortening"
invalid_response=$(curl -s -X POST http://localhost:2000/api/url/shorten \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "not-a-valid-url"}')

if echo "$invalid_response" | grep -q '"error"'; then
    print_success "Invalid URL Handling"
    TESTS_PASSED=$((TESTS_PASSED + 1))
else
    print_error "Invalid URL Handling"
    TESTS_FAILED=$((TESTS_FAILED + 1))
fi

# Test 10: Database Connectivity (via health endpoint)
print_status "Testing: Database Connectivity"
db_health=$(curl -s http://localhost:2000/health/db)
if echo "$db_health" | grep -q '"database":"Cassandra"' && echo "$db_health" | grep -q '"status":"UP"'; then
    print_success "Database Connectivity"
    TESTS_PASSED=$((TESTS_PASSED + 1))
else
    print_error "Database Connectivity"
    TESTS_FAILED=$((TESTS_FAILED + 1))
fi

echo ""
echo "📊 Test Results:"
echo "  ✅ Passed: $TESTS_PASSED"
echo "  ❌ Failed: $TESTS_FAILED"
echo "  📈 Total: $((TESTS_PASSED + TESTS_FAILED))"

if [ $TESTS_FAILED -eq 0 ]; then
    echo ""
    print_success "🎉 All tests passed!"
    exit 0
else
    echo ""
    print_error "❌ Some tests failed. Check the output above for details."
    exit 1
fi
