package com.url.shortly.analytics.consumer.config;

import com.url.shortly.analytics.consumer.repository.ClickAnalyticsRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class DatabaseInitializer implements CommandLineRunner {

    private final ClickAnalyticsRepository clickAnalyticsRepository;

    @Autowired
    public DatabaseInitializer(ClickAnalyticsRepository clickAnalyticsRepository) {
        this.clickAnalyticsRepository = clickAnalyticsRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        log.info("Initializing ClickHouse database schema...");
        clickAnalyticsRepository.createTableIfNotExists();
        log.info("Database initialization completed");
    }
}
