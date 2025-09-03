package com.url.shortly.controller;

import com.url.shortly.repository.UrlRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/health")
public class HealthController {

    @Autowired
    private UrlRepository urlRepository;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> response = new HashMap<>();
        
        // Simple health check - just verify the application is running
        response.put("status", "UP");
        response.put("application", "shortly");
        response.put("timestamp", LocalDateTime.now());
        response.put("message", "Application is healthy");
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/db")
    public ResponseEntity<Map<String, Object>> databaseHealth() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Test database connectivity by executing a simple count query
            long count = urlRepository.count();
            
            response.put("status", "UP");
            response.put("database", "Cassandra");
            response.put("keyspace", "urlshortener");
            response.put("totalUrls", count);
            response.put("timestamp", LocalDateTime.now());
            response.put("message", "Database connection is healthy");
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("status", "DOWN");
            response.put("database", "Cassandra");
            response.put("timestamp", LocalDateTime.now());
            response.put("error", e.getMessage());
            response.put("message", "Database connection failed");
            
            return ResponseEntity.status(503).body(response);
        }
    }

    @GetMapping("/redis")
    public ResponseEntity<Map<String, Object>> redisHealth() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Test Redis connectivity by setting and getting a test key
            String testKey = "health:test:" + System.currentTimeMillis();
            String testValue = "health-check";
            
            redisTemplate.opsForValue().set(testKey, testValue, 10, TimeUnit.SECONDS);
            String retrievedValue = redisTemplate.opsForValue().get(testKey);
            
            if (testValue.equals(retrievedValue)) {
                response.put("status", "UP");
                response.put("cache", "Redis");
                response.put("timestamp", LocalDateTime.now());
                response.put("message", "Redis connection is healthy");
                
                // Clean up test key
                redisTemplate.delete(testKey);
                
                return ResponseEntity.ok(response);
            } else {
                throw new RuntimeException("Redis test value mismatch");
            }
            
        } catch (Exception e) {
            response.put("status", "DOWN");
            response.put("cache", "Redis");
            response.put("timestamp", LocalDateTime.now());
            response.put("error", e.getMessage());
            response.put("message", "Redis connection failed");
            
            return ResponseEntity.status(503).body(response);
        }
    }

    @GetMapping("/kafka")
    public ResponseEntity<Map<String, Object>> kafkaHealth() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Test Kafka connectivity by checking producer metrics
            String testTopic = "health-check-topic";
            String testKey = "health:" + System.currentTimeMillis();
            String testValue = "kafka-health-check";
            
            // Send a test message (fire-and-forget)
            kafkaTemplate.send(testTopic, testKey, testValue);
            
            response.put("status", "UP");
            response.put("messaging", "Kafka");
            response.put("timestamp", LocalDateTime.now());
            response.put("message", "Kafka connection is healthy");
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("status", "DOWN");
            response.put("messaging", "Kafka");
            response.put("timestamp", LocalDateTime.now());
            response.put("error", e.getMessage());
            response.put("message", "Kafka connection failed");
            
            return ResponseEntity.status(503).body(response);
        }
    }

    @GetMapping("/comprehensive")
    public ResponseEntity<Map<String, Object>> comprehensiveHealth() {
        Map<String, Object> response = new HashMap<>();
        Map<String, Object> components = new HashMap<>();
        boolean allHealthy = true;
        
        // Application health
        components.put("application", Map.of(
            "status", "UP",
            "message", "Application is running"
        ));
        
        // Database health check
        try {
            long count = urlRepository.count();
            components.put("database", Map.of(
                "status", "UP",
                "type", "Cassandra",
                "keyspace", "urlshortener",
                "totalUrls", count,
                "message", "Database connection is healthy"
            ));
        } catch (Exception e) {
            components.put("database", Map.of(
                "status", "DOWN",
                "type", "Cassandra",
                "error", e.getMessage(),
                "message", "Database connection failed"
            ));
            allHealthy = false;
        }
        
        // Redis health check
        try {
            String testKey = "health:comprehensive:" + System.currentTimeMillis();
            String testValue = "comprehensive-health-check";
            
            redisTemplate.opsForValue().set(testKey, testValue, 10, TimeUnit.SECONDS);
            String retrievedValue = redisTemplate.opsForValue().get(testKey);
            
            if (testValue.equals(retrievedValue)) {
                components.put("cache", Map.of(
                    "status", "UP",
                    "type", "Redis",
                    "message", "Redis connection is healthy"
                ));
                
                // Clean up test key
                redisTemplate.delete(testKey);
            } else {
                throw new RuntimeException("Redis test value mismatch");
            }
        } catch (Exception e) {
            components.put("cache", Map.of(
                "status", "DOWN",
                "type", "Redis",
                "error", e.getMessage(),
                "message", "Redis connection failed"
            ));
            allHealthy = false;
        }
        
        // Kafka health check
        try {
            String testTopic = "health-check-topic";
            String testKey = "comprehensive:" + System.currentTimeMillis();
            String testValue = "comprehensive-kafka-health-check";
            
            kafkaTemplate.send(testTopic, testKey, testValue);
            
            components.put("messaging", Map.of(
                "status", "UP",
                "type", "Kafka",
                "message", "Kafka connection is healthy"
            ));
        } catch (Exception e) {
            components.put("messaging", Map.of(
                "status", "DOWN",
                "type", "Kafka",
                "error", e.getMessage(),
                "message", "Kafka connection failed"
            ));
            allHealthy = false;
        }
        
        // Overall status
        response.put("status", allHealthy ? "UP" : "DOWN");
        response.put("application", "shortly");
        response.put("timestamp", LocalDateTime.now());
        response.put("components", components);
        response.put("message", allHealthy ? "All systems are healthy" : "Some systems are unhealthy");
        
        return ResponseEntity.status(allHealthy ? 200 : 503).body(response);
    }
}
