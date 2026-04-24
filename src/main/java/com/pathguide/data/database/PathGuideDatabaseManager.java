package com.pathguide.data.database;

import com.pathguide.data.database.sql.SqlSchemaRunner;
import com.pathguide.data.database.sql.SqliteDataSourceFactory;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Objects;
import javax.sql.DataSource;

public final class PathGuideDatabaseManager implements AutoCloseable {

    private final DatabaseSettings settings;
    private HikariDataSource dataSource;

    public PathGuideDatabaseManager(DatabaseSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public synchronized void initialize() {
        if (dataSource != null) {
            return;
        }

        try {
            prepareFilesystem();
            dataSource = createDataSource();
            new SqlSchemaRunner(dataSource).runSchema("schema/sqlite/schema.sql");
            ensureDescriptionColumn();
        } catch (IOException | SQLException exception) {
            closeQuietly();
            throw new DatabaseInitializationException("Unable to initialize database.", exception);
        }
    }

    public Connection getConnection() throws SQLException {
        ensureInitialized();
        return dataSource.getConnection();
    }

    public DataSource dataSource() {
        ensureInitialized();
        return dataSource;
    }

    public DatabaseSettings settings() {
        return settings;
    }

    @Override
    public synchronized void close() {
        closeQuietly();
    }

    private void prepareFilesystem() throws IOException {
        if (!settings.isSqlite()) {
            return;
        }

        Path parent = settings.sqliteFile().toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
    }

    private HikariDataSource createDataSource() {
        if (settings.type() == DatabaseType.SQLITE) {
            return new SqliteDataSourceFactory().create(settings);
        }

        throw new UnsupportedOperationException("MySQL support is not implemented yet.");
    }

    private void ensureDescriptionColumn() throws SQLException {
        // Use IF NOT EXISTS when available to keep existing databases migration-safe.
        try (Connection connection = dataSource.getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(
                "ALTER TABLE landmarks ADD COLUMN IF NOT EXISTS description TEXT DEFAULT NULL"
            )) {
                statement.execute();
                return;
            } catch (SQLException exception) {
                if (!isIfNotExistsSyntaxIssue(exception)) {
                    throw exception;
                }
            }

            try (PreparedStatement statement = connection.prepareStatement(
                "ALTER TABLE landmarks ADD COLUMN description TEXT DEFAULT NULL"
            )) {
                statement.execute();
            } catch (SQLException exception) {
                if (!isDuplicateColumnIssue(exception)) {
                    throw exception;
                }
            }
        }
    }

    private boolean isIfNotExistsSyntaxIssue(SQLException exception) {
        String message = exception.getMessage();
        return message != null && message.contains("near \"EXISTS\"");
    }

    private boolean isDuplicateColumnIssue(SQLException exception) {
        String message = exception.getMessage();
        return message != null && message.contains("duplicate column name");
    }

    private void ensureInitialized() {
        if (dataSource == null) {
            throw new IllegalStateException("Database manager has not been initialized.");
        }
    }

    private void closeQuietly() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }
}
