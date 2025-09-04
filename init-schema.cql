-- Create keyspace
CREATE KEYSPACE IF NOT EXISTS urlshortener
WITH replication = {
    'class': 'SimpleStrategy',
    'replication_factor': 1
};

-- Use the keyspace
USE urlshortener;

-- Create URLs table matching the UrlEntity class
CREATE TABLE IF NOT EXISTS urls (
    short_code text PRIMARY KEY,
    original_url text,
    created_at timestamp
);

-- Create index for faster lookups by original_url
CREATE INDEX IF NOT EXISTS idx_original_url ON urls(original_url);
