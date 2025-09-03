package com.url.shortly.analytics.consumer.repository;

import com.url.shortly.analytics.consumer.dto.ClickEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Repository
@Slf4j
public class ClickAnalyticsRepository {

    private final JdbcTemplate clickHouseJdbcTemplate;

    @Autowired
    public ClickAnalyticsRepository(JdbcTemplate clickHouseJdbcTemplate) {
        this.clickHouseJdbcTemplate = clickHouseJdbcTemplate;
    }

    public void saveClickEvent(ClickEvent event) {
        try {
            LocalDateTime timestamp = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(event.getTimestampMs()), 
                ZoneId.systemDefault()
            );

            String sql = """
                INSERT INTO click_analytics (
                    short_code, 
                    original_url, 
                    click_timestamp, 
                    ip_address, 
                    user_agent,
                    event_date
                ) VALUES (?, ?, ?, ?, ?, ?)
                """;

            clickHouseJdbcTemplate.update(sql,
                event.getShortCode(),
                event.getOriginalUrl(),
                timestamp,
                event.getIp(),
                event.getUserAgent(),
                timestamp.toLocalDate()
            );

            log.debug("Saved click event to ClickHouse: {}", event.getShortCode());

        } catch (Exception e) {
            log.error("Failed to save click event to ClickHouse: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to save click event", e);
        }
    }

    public void createTableIfNotExists() {
        try {
            String createTableSql = """
                CREATE TABLE IF NOT EXISTS click_analytics (
                    short_code String,
                    original_url String,
                    click_timestamp DateTime,
                    ip_address String,
                    user_agent String,
                    event_date Date
                ) ENGINE = MergeTree()
                PARTITION BY event_date
                ORDER BY (short_code, click_timestamp)
                """;

            clickHouseJdbcTemplate.execute(createTableSql);
            log.info("ClickHouse table 'click_analytics' created or verified");

        } catch (Exception e) {
            log.error("Failed to create ClickHouse table: {}", e.getMessage(), e);
        }
    }
}
