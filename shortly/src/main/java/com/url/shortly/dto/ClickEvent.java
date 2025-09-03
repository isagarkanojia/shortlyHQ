package com.url.shortly.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ClickEvent {
    private String shortCode;
    private String originalUrl;
    private Long timestampMs;
    private String ip;
    private String userAgent;
    private String referer;

    public ClickEvent() {}

    public ClickEvent(String shortCode, String originalUrl, Long timestampMs, String ip, String userAgent, String referer) {
        this.shortCode = shortCode;
        this.originalUrl = originalUrl;
        this.timestampMs = timestampMs;
        this.ip = ip;
        this.userAgent = userAgent;
        this.referer = referer;
    }

    public String getShortCode() { return shortCode; }
    public void setShortCode(String shortCode) { this.shortCode = shortCode; }

    public String getOriginalUrl() { return originalUrl; }
    public void setOriginalUrl(String originalUrl) { this.originalUrl = originalUrl; }

    public Long getTimestampMs() { return timestampMs; }
    public void setTimestampMs(Long timestampMs) { this.timestampMs = timestampMs; }

    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }

    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }

    public String getReferer() { return referer; }
    public void setReferer(String referer) { this.referer = referer; }
}
