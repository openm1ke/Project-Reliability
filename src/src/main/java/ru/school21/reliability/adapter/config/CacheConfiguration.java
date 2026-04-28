package ru.school21.reliability.adapter.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Configures local Caffeine cache for external game details responses. */
@Configuration
@EnableConfigurationProperties(GameDetailsCacheProperties.class)
public class CacheConfiguration {

  /** Cache manager with TTL and max size limits configured from Spring properties. */
  @Bean
  CacheManager cacheManager(GameDetailsCacheProperties properties) {
    CaffeineCacheManager cacheManager = new CaffeineCacheManager();
    cacheManager.setCacheNames(List.of("gameDetails"));
    cacheManager.setCaffeine(
        Caffeine.newBuilder()
            .expireAfterWrite(properties.getTtl())
            .maximumSize(properties.getMaximumSize()));
    return cacheManager;
  }
}
