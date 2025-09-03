package com.url.shortly.analytics.consumer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClickEvent {
    private String shortCode;
    private String originalUrl;
    private long timestampMs;
    private String ip;
    private String userAgent;
}
