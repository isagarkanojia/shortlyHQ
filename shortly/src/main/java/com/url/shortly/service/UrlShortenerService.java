package com.url.shortly.service;

import com.url.shortly.dto.UrlShortenResponse;
import com.url.shortly.entity.UrlEntity;
import com.url.shortly.repository.UrlRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class UrlShortenerService {
    
    @Autowired
    private UrlRepository urlRepository;
    
    @Autowired
    private RedisTemplate<String, String> redisTemplate;
    
    @Value("${shortly.base-url}")
    private String baseUrl;
    
    private static final String CACHE_PREFIX = "url:";
    private static final int CACHE_TTL_MINUTES = 60;
    
    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int SHORT_CODE_LENGTH = 7; // Increased to 7 for better collision resistance
    
    public UrlShortenResponse shortenUrl(String originalUrl) {
        // Validate URL
        if (originalUrl == null || originalUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("URL cannot be null or empty");
        }
        
        // Add http:// if protocol is missing
        if (!originalUrl.startsWith("http://") && !originalUrl.startsWith("https://")) {
            originalUrl = "http://" + originalUrl;
        }
        
        // Generate unique short code
        String shortCode = generateUniqueShortCode();
        
        // Store the mapping in Cassandra
        UrlEntity urlEntity = new UrlEntity(shortCode, originalUrl, LocalDateTime.now());
        urlRepository.save(urlEntity);
        
        // Create shortened URL using configurable base URL
        String shortenedUrl = baseUrl + "/" + shortCode;
        
        return new UrlShortenResponse(originalUrl, shortenedUrl, shortCode);
    }
    
    public String getOriginalUrl(String shortCode) {
        // Check cache first
        String cacheKey = CACHE_PREFIX + shortCode;
        String cachedUrl = redisTemplate.opsForValue().get(cacheKey);
        
        if (cachedUrl != null) {
            return cachedUrl;
        }
        
        // If not in cache, query database
        Optional<UrlEntity> urlEntity = urlRepository.findByShortCode(shortCode);
        if (urlEntity.isPresent()) {
            String originalUrl = urlEntity.get().getOriginalUrl();
            // Cache the result
            redisTemplate.opsForValue().set(cacheKey, originalUrl, CACHE_TTL_MINUTES, TimeUnit.MINUTES);
            return originalUrl;
        }
        
        return null;
    }
    

    
    public void evictUrlCache(String shortCode) {
        // Remove from cache
        String cacheKey = CACHE_PREFIX + shortCode;
        redisTemplate.delete(cacheKey);
    }
    
    private String generateUniqueShortCode() {
        String shortCode;
        int attempts = 0;
        int maxAttempts = 100; // Prevent infinite loops
        
        do {
            shortCode = generateUUIDBasedCode();
            attempts++;
            
            if (attempts > maxAttempts) {
                throw new RuntimeException("Unable to generate unique short code after " + maxAttempts + " attempts");
            }
        } while (urlRepository.existsById(shortCode));
        
        return shortCode;
    }
    
    private String generateUUIDBasedCode() {
        // Generate UUID for maximum randomness
        UUID uuid = UUID.randomUUID();
        
        // Convert UUID to Base62 for URL safety
        String uuidString = uuid.toString().replace("-", ""); // Remove hyphens
        
        // Use first 7 characters for consistent length
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < SHORT_CODE_LENGTH; i++) {
            // Convert hex character to Base62
            char hexChar = uuidString.charAt(i);
            int value = Character.digit(hexChar, 16); // Convert hex to decimal
            sb.append(CHARACTERS.charAt(value % CHARACTERS.length()));
        }
        
        return sb.toString();
    }
}
