package com.pathguide.config;

import com.pathguide.data.database.DatabaseSettings;
import com.pathguide.data.database.DatabaseType;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Logger;
import org.bukkit.configuration.file.FileConfiguration;

public record StorageConfig(
    DatabaseType type,
    String sqliteFileName,
    String host,
    int port,
    String database,
    String username,
    String password
) {
    private static final Logger LOGGER = Logger.getLogger(StorageConfig.class.getName());

    public StorageConfig {
        Objects.requireNonNull(type, "type");
        sqliteFileName = Objects.requireNonNullElse(sqliteFileName, "pathguide.db");
        host = Objects.requireNonNullElse(host, "127.0.0.1");
        database = Objects.requireNonNullElse(database, "pathguide");
        username = Objects.requireNonNullElse(username, "");
        password = Objects.requireNonNullElse(password, "");
    }

    public static StorageConfig from(FileConfiguration configuration) {
        String rawType = configuration.getString("storage.type", DatabaseType.SQLITE.name());
        DatabaseType type = parseDatabaseType(rawType);

        return new StorageConfig(
            type,
            configuration.getString("storage.sqlite.file", "pathguide.db"),
            configuration.getString("storage.mysql.host", "127.0.0.1"),
            configuration.getInt("storage.mysql.port", 3306),
            configuration.getString("storage.mysql.database", "pathguide"),
            configuration.getString("storage.mysql.username", ""),
            configuration.getString("storage.mysql.password", "")
        );
    }

    private static DatabaseType parseDatabaseType(String rawType) {
        String normalized = rawType == null ? DatabaseType.SQLITE.name() : rawType.trim();
        try {
            return DatabaseType.valueOf(normalized.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            LOGGER.warning("Invalid storage.type: '" + normalized + "'. Falling back to SQLITE.");
            return DatabaseType.SQLITE;
        }
    }

    public DatabaseSettings toDatabaseSettings(Path dataDirectory) {
        if (type == DatabaseType.SQLITE) {
            return DatabaseSettings.sqlite(dataDirectory.resolve(sqliteFileName));
        }

        return new DatabaseSettings(type, null, host, port, database, username, password, 4);
    }
}
