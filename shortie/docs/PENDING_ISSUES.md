# Pending Issues & TODO Items

## 🐛 **Current Issues**

### 1. **Redis TTL Not Working** ✅ **FIXED**
- **Issue**: Cache entries have TTL = -1 (no expiration)
- **Expected**: Cache entries should expire after 1 hour (60 minutes)
- **Root Cause**: Multiple RedisTemplate beans causing configuration conflicts
- **Solution Applied**: 
  - Added `@Primary` annotation to custom RedisTemplate
  - Fixed HealthController to use `RedisTemplate<String, String>`
  - Updated TTL from 10 to 60 minutes
- **Status**: ✅ **RESOLVED** - TTL now working correctly (3595 seconds ≈ 60 minutes)
- **Verification**: Tested with Redis CLI - `TTL "url:KFNKNGO"` returns 3595 seconds

### 2. **Invalid URL Handling Test Failing**
- **Issue**: Test expects error for invalid URLs, but API accepts them
- **Current Behavior**: API adds `http://` prefix to invalid URLs
- **Test Expectation**: API should return error for invalid URLs
- **Impact**: 1 test failing (8/9 tests passing)
- **Priority**: Low
- **Options**:
  - Add proper URL validation
  - Update test to match current behavior
  - Keep current user-friendly behavior

### 3. **Info API Serialization Issue**
- **Issue**: Info API caused Redis serialization errors
- **Status**: Temporarily removed
- **Impact**: No info endpoint available
- **Priority**: Low
- **Solution**: Implement with proper serialization or direct DB access

## 🔧 **Technical Debt**

### 1. **Redis Configuration** ✅ **FIXED**
- **Issue**: Potential conflict between custom and default Redis templates
- **Root Cause**: Spring Boot auto-configuring default `RedisTemplate<String, Object>` alongside custom `RedisTemplate<String, String>`
- **Solution Applied**: Added `@Primary` annotation to custom RedisTemplate to make it the primary bean
- **Status**: ✅ **RESOLVED** - Single, consistent Redis template configuration

### 2. **Cache Key Format**
- **Current**: `urls::{shortCode}` (unexpected format)
- **Expected**: `url:{shortCode}` (based on CACHE_PREFIX)
- **Investigation**: Why the key format is different

### 3. **Serialization Format**
- **Current**: Binary serialization (not pure strings)
- **Expected**: String-to-string mapping
- **Investigation**: Why StringRedisSerializer isn't working as expected

## 📋 **TODO Items**

### **High Priority**
- [ ] Fix Redis TTL configuration
- [ ] Verify Redis template is being used correctly
- [ ] Test cache expiration behavior

### **Medium Priority**
- [ ] Add proper URL validation
- [ ] Implement info API with correct serialization
- [ ] Add cache monitoring and metrics

### **Low Priority**
- [ ] Fix failing test (Invalid URL Handling)
- [ ] Add cache statistics endpoint
- [ ] Implement cache warming strategies

## 🧪 **Testing Needed**

### **Redis TTL Testing**
```bash
# Test cache expiration
1. Create URL
2. Access URL (should cache)
3. Check TTL value
4. Wait for expiration
5. Verify cache is cleared
```

### **Cache Performance Testing**
```bash
# Test cache hit/miss ratios
1. Monitor Redis operations
2. Measure response times
3. Verify cache effectiveness
```

## 📊 **Current Status**

- ✅ **Core Functionality**: Working (shorten + redirect)
- ✅ **Health Monitoring**: All endpoints working
- ✅ **Docker Deployment**: Production ready
- ✅ **Redis Caching**: Working (but TTL issue)
- ⚠️ **Test Coverage**: 8/9 tests passing (89%)
- ❌ **TTL Configuration**: Not working

## 🔍 **Investigation Steps**

### **Redis TTL Issue**
1. Check Spring Redis configuration
2. Verify Redis template bean usage
3. Test TTL with manual Redis commands
4. Check for configuration conflicts

### **Cache Key Format**
1. Investigate why keys use `urls::` instead of `url:`
2. Check if there are multiple Redis templates
3. Verify CACHE_PREFIX usage

### **Serialization**
1. Check why StringRedisSerializer isn't working
2. Investigate binary serialization format
3. Test with different serialization approaches

## 📝 **Notes**

- All core functionality is working
- System is production-ready for basic use
- TTL issue doesn't affect functionality, just memory usage
- Cache is working, just not expiring properly
- Need to investigate Spring Redis configuration conflicts
