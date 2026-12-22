package com.testagent.migration;

import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LegacySettingsCleanupTest {

    @Test
    void migrationAndStartupCleanupRemoveOnlyTheLegacySetting() {
        EmbeddedDatabase db = new EmbeddedDatabaseBuilder().generateUniqueName(true)
                .setType(EmbeddedDatabaseType.H2).build();
        try {
            JdbcTemplate jdbc = new JdbcTemplate(db);
            jdbc.execute("CREATE TABLE system_settings (setting_key VARCHAR(64) PRIMARY KEY, setting_value TEXT)");
            jdbc.update("INSERT INTO system_settings VALUES ('llm_model', 'example'), ('llm_api_key', 'obsolete')");
            new ResourceDatabasePopulator(new ClassPathResource(
                    "db/migration/mysql/V19__remove_legacy_llm_api_key.sql")).execute(db);
            assertEquals("llm_model", jdbc.queryForObject("SELECT setting_key FROM system_settings", String.class));

            jdbc.update("INSERT INTO system_settings VALUES ('llm_api_key', 'obsolete')");
            ConcurrentMapCacheManager caches = new ConcurrentMapCacheManager("settings");
            Cache settings = caches.getCache("settings");
            settings.put("llm", "obsolete");
            settings.put("generationParams", "keep");
            LegacySettingsCleanup cleanup = new LegacySettingsCleanup(jdbc, caches);
            cleanup.run(null);
            cleanup.run(null);
            assertEquals("llm_model", jdbc.queryForObject("SELECT setting_key FROM system_settings", String.class));
            assertNull(settings.get("llm"));
            assertEquals("keep", settings.get("generationParams", String.class));
        } finally {
            db.shutdown();
        }
    }
}
