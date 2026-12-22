package com.testagent.migration;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** 清除旧版本写入的密钥和带有密钥前缀的缓存。默认 H2 不运行 Flyway。 */
@Component
public class LegacySettingsCleanup implements ApplicationRunner {

    private final JdbcTemplate jdbc;
    private final CacheManager caches;

    public LegacySettingsCleanup(JdbcTemplate jdbc, CacheManager caches) {
        this.jdbc = jdbc;
        this.caches = caches;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbc.update("DELETE FROM system_settings WHERE setting_key = ?", "llm_api_key");
        Cache settings = caches.getCache("settings");
        if (settings != null) {
            settings.evict("llm");
        }
    }
}
