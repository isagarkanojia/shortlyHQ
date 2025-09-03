package com.url.shortly.controller;

import com.url.shortly.service.UrlShortenerService;
import com.url.shortly.service.AnalyticsProducer;
import com.url.shortly.dto.ClickEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import jakarta.servlet.http.HttpServletRequest;

@RestController
public class RedirectController {
    
    @Autowired
    private UrlShortenerService urlShortenerService;

    @Autowired
    private AnalyticsProducer analyticsProducer;
    
    @GetMapping("/{shortCode}")
    public ResponseEntity<Void> redirectToOriginalUrl(@PathVariable String shortCode, HttpServletRequest request) {
        String originalUrl = urlShortenerService.getOriginalUrl(shortCode);
        
        if (originalUrl != null) {
            // Fire-and-forget analytics event
            ClickEvent event = new ClickEvent(
                    shortCode,
                    originalUrl,
                    System.currentTimeMillis(),
                    request.getRemoteAddr(),
                    request.getHeader("User-Agent"),
                    request.getHeader("Referer")
            );
            analyticsProducer.sendClickEvent(shortCode, event);

            return ResponseEntity.status(302)
                    .location(URI.create(originalUrl))
                    .build();
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
