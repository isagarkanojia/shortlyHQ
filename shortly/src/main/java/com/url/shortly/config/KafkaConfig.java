package com.url.shortly.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;

import jakarta.annotation.PostConstruct;

@Configuration
@EnableKafka
public class KafkaConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaConfig.class);

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${shortly.analytics.topic}")
    private String analyticsTopic;

    @PostConstruct
    public void logKafkaConfig() {
        log.info("Kafka Configuration:");
        log.info("  Bootstrap Servers: {}", bootstrapServers);
        log.info("  Analytics Topic: {}", analyticsTopic);
    }
}
