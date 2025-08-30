package com.url.shortie.dto;

public class UrlShortenRequest {
    private String originalUrl;

    // Default constructor
    public UrlShortenRequest() {}

    // Constructor with parameter
    public UrlShortenRequest(String originalUrl) {
        this.originalUrl = originalUrl;
    }

    // Getter and setter
    public String getOriginalUrl() {
        return originalUrl;
    }

    public void setOriginalUrl(String originalUrl) {
        this.originalUrl = originalUrl;
    }
}
