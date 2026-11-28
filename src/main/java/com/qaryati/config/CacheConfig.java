package com.qaryati.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String VILLAGE_SEARCH = "villageSearch";
    public static final String LANDMARKS_BY_VILLAGE = "landmarksByVillage";
    public static final String EVENTS_BY_VILLAGE = "eventsByVillage";
    public static final String HERITAGE_ITEMS_BY_VILLAGE = "heritageItemsByVillage";

    @Bean
    CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager(
                VILLAGE_SEARCH,
                LANDMARKS_BY_VILLAGE,
                EVENTS_BY_VILLAGE,
                HERITAGE_ITEMS_BY_VILLAGE);
        manager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(500)
                .expireAfterWrite(Duration.ofMinutes(5)));
        return manager;
    }
}