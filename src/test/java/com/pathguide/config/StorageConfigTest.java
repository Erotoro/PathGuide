package com.pathguide.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.pathguide.data.database.DatabaseType;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class StorageConfigTest {

    @Test
    void fallsBackToSqliteWhenStorageTypeIsInvalid() {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("storage.type", "POSTGRES");

        StorageConfig storageConfig = StorageConfig.from(configuration);

        assertThat(storageConfig.type()).isEqualTo(DatabaseType.SQLITE);
    }
}
