package com.url.shortie.service;

import com.url.shortie.dto.UrlShortenResponse;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

@Service
public class UrlShortenerService {
    
    private final Map<String, String> urlMap = new HashMap<>();
    private final Random random = new Random();
    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int SHORT_CODE_LENGTH = 6;
    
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
        
        // Store the mapping
        urlMap.put(shortCode, originalUrl);
        
        // Create shortened URL (you can customize the base URL)
        String shortenedUrl = "http://localhost:2000/" + shortCode;
        
        return new UrlShortenResponse(originalUrl, shortenedUrl, shortCode);
    }
    
    public String getOriginalUrl(String shortCode) {
        return urlMap.get(shortCode);
    }
    
    private String generateUniqueShortCode() {
        String shortCode;
        do {
            shortCode = generateRandomString();
        } while (urlMap.containsKey(shortCode));
        return shortCode;
    }
    
    private String generateRandomString() {
        StringBuilder sb = new StringBuilder(SHORT_CODE_LENGTH);
        for (int i = 0; i < SHORT_CODE_LENGTH; i++) {
            sb.append(CHARACTERS.charAt(random.nextInt(CHARACTERS.length())));
        }
        return sb.toString();
    }
}
