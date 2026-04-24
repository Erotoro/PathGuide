package com.pathguide.data.database.sql;

import com.pathguide.data.database.DatabaseSettings;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public final class SqliteDataSourceFactory {

    public HikariDataSource create(DatabaseSettings settings) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("PathGuide-SQLite");
        config.setJdbcUrl("jdbc:sqlite:" + settings.sqliteFile().toAbsolutePath());
        config.setDriverClassName("org.sqlite.JDBC");
        config.setMaximumPoolSize(settings.maximumPoolSize());
        config.setMinimumIdle(1);
        config.setAutoCommit(true);
        config.setConnectionTestQuery("SELECT 1");
        config.addDataSourceProperty("foreign_keys", "ON");

        return new HikariDataSource(config);
    }
}
