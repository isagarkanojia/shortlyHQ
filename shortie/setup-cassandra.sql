-- Cassandra 5.0 setup script
-- Run this in cqlsh after starting Cassandra

-- Create keyspace with modern syntax
CREATE KEYSPACE IF NOT EXISTS urlshortener 
WITH replication = {
    'class': 'SimpleStrategy', 
    'replication_factor': 1
};

-- Use the keyspace
USE urlshortener;

-- Create table for URL mappings with modern features
CREATE TABLE IF NOT EXISTS urls (
    short_code TEXT PRIMARY KEY,
    original_url TEXT,
    created_at TIMESTAMP,
    access_count COUNTER
);

-- Create index for faster lookups
CREATE INDEX IF NOT EXISTS ON urls (created_at);

-- Create materialized view for analytics (optional)
CREATE MATERIALIZED VIEW IF NOT EXISTS urls_by_date AS
    SELECT short_code, original_url, created_at
    FROM urls
    WHERE created_at IS NOT NULL
    PRIMARY KEY (created_at, short_code)
    WITH CLUSTERING ORDER BY (short_code ASC);
