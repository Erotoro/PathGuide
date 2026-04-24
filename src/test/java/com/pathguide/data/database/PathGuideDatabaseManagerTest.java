package com.pathguide.data.database;

import static org.assertj.core.api.Assertions.assertThat;

import com.pathguide.data.repository.DatabaseLandmarkRepository;
import com.pathguide.data.repository.sql.SqliteLandmarkRepository;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PathGuideDatabaseManagerTest {

    @TempDir
    Path tempDir;

    @Test
    void initializeCreatesLandmarksTableAndIndexes() throws Exception {
        Path databaseFile = tempDir.resolve("pathguide.db");
        DatabaseSettings settings = DatabaseSettings.sqlite(databaseFile);

        try (PathGuideDatabaseManager databaseManager = new PathGuideDatabaseManager(settings)) {
            databaseManager.initialize();

            try (Connection connection = databaseManager.getConnection();
                 Statement statement = connection.createStatement()) {
                assertThat(tableExists(statement, "landmarks")).isTrue();
                assertThat(indexExists(statement, "idx_landmarks_public_name")).isTrue();
                assertThat(indexExists(statement, "uq_landmarks_public_name")).isTrue();
                assertThat(indexExists(statement, "uq_landmarks_private_owner_name")).isTrue();
                assertThat(indexExists(statement, "uq_landmarks_marker")).isTrue();
            }
        }

        assertThat(Files.exists(databaseFile)).isTrue();
    }

    @Test
    void repositoryPersistsAndReadsLandmarksUsingInitializedSchema() throws Exception {
        Path databaseFile = tempDir.resolve("pathguide.db");
        DatabaseSettings settings = DatabaseSettings.sqlite(databaseFile);

        try (PathGuideDatabaseManager databaseManager = new PathGuideDatabaseManager(settings)) {
            databaseManager.initialize();
            DatabaseLandmarkRepository repository = new SqliteLandmarkRepository(databaseManager);

            Landmark landmark = sampleLandmark("Spawn", "spawn", LandmarkVisibility.PUBLIC, UUID.randomUUID());
            Landmark created = repository.create(landmark);

            assertThat(created.id()).isPresent();
            assertThat(repository.findPublicByNormalizedName("spawn")).contains(created);
        }
    }

    @Test
    void initializeLoadsSchemaEvenWhenThreadContextClassLoaderCannotSeePluginResources() throws Exception {
        Path databaseFile = tempDir.resolve("pathguide-context-loader.db");
        DatabaseSettings settings = DatabaseSettings.sqlite(databaseFile);
        ClassLoader previousClassLoader = Thread.currentThread().getContextClassLoader();
        ClassLoader isolatedClassLoader = new ClassLoader(null) {
        };

        try {
            Thread.currentThread().setContextClassLoader(isolatedClassLoader);

            try (PathGuideDatabaseManager databaseManager = new PathGuideDatabaseManager(settings)) {
                databaseManager.initialize();

                try (Connection connection = databaseManager.getConnection();
                     Statement statement = connection.createStatement()) {
                    assertThat(tableExists(statement, "landmarks")).isTrue();
                }
            }
        } finally {
            Thread.currentThread().setContextClassLoader(previousClassLoader);
        }
    }

    private boolean tableExists(Statement statement, String name) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = '" + name + "'")) {
            return resultSet.next();
        }
    }

    private boolean indexExists(Statement statement, String name) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
            "SELECT name FROM sqlite_master WHERE type = 'index' AND name = '" + name + "'")) {
            return resultSet.next();
        }
    }

    private Landmark sampleLandmark(
        String originalName,
        String normalizedName,
        LandmarkVisibility visibility,
        UUID ownerUuid
    ) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        return Landmark.newLandmark(
            ownerUuid,
            "world",
            10.5D,
            64.0D,
            12.5D,
            originalName,
            normalizedName,
            visibility,
            "world",
            10,
            64,
            12,
            now,
            now
        );
    }
}
