package com.pathguide.data.database.sql;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import javax.sql.DataSource;

public final class SqlSchemaRunner {

    private final DataSource dataSource;

    public SqlSchemaRunner(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    public void runSchema(String resourcePath) throws SQLException, IOException {
        String sql = readResource(resourcePath);
        String[] statements = sql.split(";\\s*(?:\\R|$)");

        try (Connection connection = dataSource.getConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                for (String candidate : statements) {
                    String sqlStatement = candidate.trim();
                    if (!sqlStatement.isEmpty()) {
                        statement.execute(sqlStatement);
                    }
                }
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(previousAutoCommit);
            }
        }
    }

    private String readResource(String resourcePath) throws IOException {
        try (InputStream inputStream = openResource(resourcePath)) {
            if (inputStream == null) {
                throw new IOException("Missing schema resource: " + resourcePath);
            }

            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private InputStream openResource(String resourcePath) {
        ClassLoader classLoader = SqlSchemaRunner.class.getClassLoader();
        InputStream inputStream = classLoader.getResourceAsStream(resourcePath);
        if (inputStream != null) {
            return inputStream;
        }

        ClassLoader contextClassLoader = Thread.currentThread().getContextClassLoader();
        if (contextClassLoader != null && contextClassLoader != classLoader) {
            return contextClassLoader.getResourceAsStream(resourcePath);
        }

        return null;
    }
}
