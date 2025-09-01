package com.url.shortly.dto;

public class UrlShortenResponse {
    private String originalUrl;
    private String shortenedUrl;
    private String shortCode;

    // Default constructor
    public UrlShortenResponse() {}

    // Constructor with parameters
    public UrlShortenResponse(String originalUrl, String shortenedUrl, String shortCode) {
        this.originalUrl = originalUrl;
        this.shortenedUrl = shortenedUrl;
        this.shortCode = shortCode;
    }

    // Getters and setters
    public String getOriginalUrl() {
        return originalUrl;
    }

    public void setOriginalUrl(String originalUrl) {
        this.originalUrl = originalUrl;
    }

    public String getShortenedUrl() {
        return shortenedUrl;
    }

    public void setShortenedUrl(String shortenedUrl) {
        this.shortenedUrl = shortenedUrl;
    }

    public String getShortCode() {
        return shortCode;
    }

    public void setShortCode(String shortCode) {
        this.shortCode = shortCode;
    }
}
