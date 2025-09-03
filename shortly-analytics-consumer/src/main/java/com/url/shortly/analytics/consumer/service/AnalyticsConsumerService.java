package com.url.shortly.analytics.consumer.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.url.shortly.analytics.consumer.dto.ClickEvent;
import com.url.shortly.analytics.consumer.repository.ClickAnalyticsRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class AnalyticsConsumerService {

    private final ObjectMapper objectMapper;
    private final ClickAnalyticsRepository clickAnalyticsRepository;

    @Autowired
    public AnalyticsConsumerService(ObjectMapper objectMapper, ClickAnalyticsRepository clickAnalyticsRepository) {
        this.objectMapper = objectMapper;
        this.clickAnalyticsRepository = clickAnalyticsRepository;
    }

    @KafkaListener(topics = "${analytics.topic:click_events}", 
                   containerFactory = "kafkaListenerContainerFactory")
    public void consumeClickEvent(@Payload String message,
                                  @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
                                  @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                                  @Header(KafkaHeaders.OFFSET) long offset,
                                  Acknowledgment acknowledgment) {
        try {
            log.debug("Received message from topic: {}, partition: {}, offset: {}", topic, partition, offset);
            
            ClickEvent event = objectMapper.readValue(message, ClickEvent.class);
            log.info("Processing click event: shortCode={}, url={}", event.getShortCode(), event.getOriginalUrl());
            
            // Save to ClickHouse
            clickAnalyticsRepository.saveClickEvent(event);
            
            // Acknowledge the message
            acknowledgment.acknowledge();
            
            log.info("Successfully processed and saved click event: {}", event.getShortCode());
            
        } catch (JsonProcessingException e) {
            log.error("Error deserializing click event from topic {}: {}", topic, e.getMessage());
            // Acknowledge to skip this malformed message
            acknowledgment.acknowledge();
            
        } catch (Exception e) {
            log.error("Error processing click event from topic {}: {}", topic, e.getMessage(), e);
            // Don't acknowledge - this will cause retry
            throw new RuntimeException("Failed to process click event", e);
        }
    }
}
