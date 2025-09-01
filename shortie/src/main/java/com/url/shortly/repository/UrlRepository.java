package com.url.shortly.repository;

import com.url.shortly.entity.UrlEntity;
import org.springframework.data.cassandra.repository.CassandraRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UrlRepository extends CassandraRepository<UrlEntity, String> {
    
    Optional<UrlEntity> findByShortCode(String shortCode);
}
