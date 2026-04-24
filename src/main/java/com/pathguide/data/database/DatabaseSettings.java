package com.pathguide.data.database;

import java.nio.file.Path;
import java.util.Objects;

public record DatabaseSettings(
    DatabaseType type,
    Path sqliteFile,
    String host,
    int port,
    String database,
    String username,
    String password,
    int maximumPoolSize
) {

    public DatabaseSettings {
        Objects.requireNonNull(type, "type");
        if (maximumPoolSize < 1) {
            throw new IllegalArgumentException("maximumPoolSize must be at least 1.");
        }
    }

    public static DatabaseSettings sqlite(Path sqliteFile) {
        Objects.requireNonNull(sqliteFile, "sqliteFile");
        return new DatabaseSettings(
            DatabaseType.SQLITE,
            sqliteFile,
            "",
            3306,
            "",
            "",
            "",
            1
        );
    }

    public boolean isSqlite() {
        return type == DatabaseType.SQLITE;
    }
}
