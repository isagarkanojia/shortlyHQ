package com.url.shortly.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.url.shortly.dto.ClickEvent;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import java.util.concurrent.CompletableFuture;

@Service
public class AnalyticsProducer {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${shortly.analytics.topic}")
    private String topic;

    public AnalyticsProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() {
        log.info("AnalyticsProducer initialized with topic: {}", topic);
    }

    public void sendClickEvent(String key, ClickEvent event) {
        try {
            String payload;
            try {
                payload = objectMapper.writeValueAsString(event);
            } catch (JsonProcessingException e) {
                log.warn("Failed to serialize ClickEvent, sending as toString(): {}", e.getMessage());
                payload = event.toString();
            }
            
            CompletableFuture<org.springframework.kafka.support.SendResult<String, String>> future =
                    kafkaTemplate.send(topic, key, payload);

            future.whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Failed to send click event: {}", ex.getMessage());
                } else if (result != null) {
                    RecordMetadata md = result.getRecordMetadata();
                    log.debug("Click event sent: topic={}, partition={}, offset={}", md.topic(), md.partition(), md.offset());
                }
            });
        } catch (Exception e) {
            // Don't let Kafka failures break the redirect
            log.error("Analytics producer failed, continuing without event: {}", e.getMessage());
        }
    }
}
