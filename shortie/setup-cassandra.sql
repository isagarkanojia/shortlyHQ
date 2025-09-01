-- Cassandra setup script
-- Run this in cqlsh after starting Cassandra

-- Create keyspace
CREATE KEYSPACE urlshortener 
WITH replication = {'class': 'SimpleStrategy', 'replication_factor': 1};

-- Use the keyspace
USE urlshortener;

-- Create table for URL mappings
CREATE TABLE urls (
    short_code TEXT PRIMARY KEY,
    original_url TEXT,
    created_at TIMESTAMP
);

-- Create index for faster lookups (optional)
CREATE INDEX ON urls (created_at);
