package com.pathguide.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;

import com.pathguide.config.StorageConfig;
import com.pathguide.data.database.DatabaseType;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class PathGuideApplicationStorageFallbackTest {

    @Test
    void fallsBackToSqliteWhenMysqlIsConfigured() {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("storage.type", "MYSQL");

        List<String> warnings = new ArrayList<>();
        StorageConfig storageConfig = PathGuideApplication.resolveStorageConfig(configuration, warnings::add);

        assertThat(storageConfig.type()).isEqualTo(DatabaseType.SQLITE);
        assertThat(warnings).contains("MySQL storage is not yet implemented. Falling back to SQLite.");
    }
}
