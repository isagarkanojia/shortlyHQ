package com.url.shortie.controller;

import com.url.shortie.dto.UrlShortenRequest;
import com.url.shortie.dto.UrlShortenResponse;
import com.url.shortie.service.UrlShortenerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/url")
@CrossOrigin(origins = "*")
public class UrlController {
    
    @Autowired
    private UrlShortenerService urlShortenerService;
    
    @Value("${shortie.base-url}")
    private String baseUrl;
    
    @PostMapping("/shorten")
    public ResponseEntity<UrlShortenResponse> shortenUrl(@RequestBody UrlShortenRequest request) {
        try {
            UrlShortenResponse response = urlShortenerService.shortenUrl(request.getOriginalUrl());
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @GetMapping("/info/{shortCode}")
    public ResponseEntity<UrlShortenResponse> getUrlInfo(@PathVariable String shortCode) {
        String originalUrl = urlShortenerService.getOriginalUrl(shortCode);
        
        if (originalUrl != null) {
            String shortenedUrl = baseUrl + "/" + shortCode;
            UrlShortenResponse response = new UrlShortenResponse(originalUrl, shortenedUrl, shortCode);
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
