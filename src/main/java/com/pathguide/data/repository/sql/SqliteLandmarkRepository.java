package com.pathguide.data.repository.sql;

import com.pathguide.data.database.PathGuideDatabaseManager;
import com.pathguide.data.repository.DatabaseLandmarkRepository;
import com.pathguide.data.repository.DuplicateLandmarkException;
import com.pathguide.data.repository.LandmarkNotFoundException;
import com.pathguide.data.repository.RepositoryException;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class SqliteLandmarkRepository implements DatabaseLandmarkRepository {

    private static final String SELECT_COLUMNS = """
        SELECT id, owner_uuid, world_name, x, y, z, name_original, name_normalized,
               visibility, marker_world, marker_x, marker_y, marker_z, created_at, updated_at, description
          FROM landmarks
        """;

    private final PathGuideDatabaseManager databaseManager;
    private final JdbcLandmarkMapper mapper;

    public SqliteLandmarkRepository(PathGuideDatabaseManager databaseManager) {
        this.databaseManager = Objects.requireNonNull(databaseManager, "databaseManager");
        this.mapper = new JdbcLandmarkMapper();
    }

    @Override
    public Landmark create(Landmark landmark) {
        Objects.requireNonNull(landmark, "landmark");

        String sql = """
            INSERT INTO landmarks (
                owner_uuid, world_name, x, y, z, name_original, name_normalized,
                visibility, marker_world, marker_x, marker_y, marker_z, created_at, updated_at, description
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindLandmarkInsert(statement, landmark);
            statement.executeUpdate();

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (!generatedKeys.next()) {
                    throw new RepositoryException("Database did not return a generated id for the landmark.");
                }

                return landmark.withId(generatedKeys.getLong(1));
            }
        } catch (SQLException exception) {
            throw translateException("Unable to create landmark.", landmark.visibility(), exception);
        }
    }

    @Override
    public boolean delete(long landmarkId) {
        String sql = "DELETE FROM landmarks WHERE id = ?";

        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, landmarkId);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new RepositoryException("Unable to delete landmark " + landmarkId + ".", exception);
        }
    }

    @Override
    public Landmark rename(long landmarkId, String newOriginalName, String newNormalizedName, Instant updatedAt) {
        Landmark current = requireById(landmarkId);
        String sql = """
            UPDATE landmarks
               SET name_original = ?, name_normalized = ?, updated_at = ?
             WHERE id = ?
            """;

        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, newOriginalName);
            statement.setString(2, newNormalizedName);
            statement.setLong(3, updatedAt.toEpochMilli());
            statement.setLong(4, landmarkId);

            if (statement.executeUpdate() == 0) {
                throw new LandmarkNotFoundException(landmarkId);
            }

            return new Landmark(
                current.id(),
                current.ownerUuid(),
                current.worldName(),
                current.x(),
                current.y(),
                current.z(),
                newOriginalName,
                newNormalizedName,
                current.visibility(),
                current.markerWorld(),
                current.markerX(),
                current.markerY(),
                current.markerZ(),
                current.createdAt(),
                updatedAt,
                current.description()
            );
        } catch (SQLException exception) {
            throw translateException("Unable to rename landmark " + landmarkId + ".", current.visibility(), exception);
        }
    }

    @Override
    public Landmark updateVisibility(long landmarkId, LandmarkVisibility visibility, Instant updatedAt) {
        Landmark current = requireById(landmarkId);
        String sql = """
            UPDATE landmarks
               SET visibility = ?, updated_at = ?
             WHERE id = ?
            """;

        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, visibility.name());
            statement.setLong(2, updatedAt.toEpochMilli());
            statement.setLong(3, landmarkId);

            if (statement.executeUpdate() == 0) {
                throw new LandmarkNotFoundException(landmarkId);
            }

            return new Landmark(
                current.id(),
                current.ownerUuid(),
                current.worldName(),
                current.x(),
                current.y(),
                current.z(),
                current.originalName(),
                current.normalizedName(),
                visibility,
                current.markerWorld(),
                current.markerX(),
                current.markerY(),
                current.markerZ(),
                current.createdAt(),
                updatedAt,
                current.description()
            );
        } catch (SQLException exception) {
            throw translateException("Unable to update landmark visibility " + landmarkId + ".", current.visibility(), exception);
        }
    }

    @Override
    public Optional<Landmark> findById(long landmarkId) {
        return findSingle(SELECT_COLUMNS + " WHERE id = ?", statement -> statement.setLong(1, landmarkId));
    }

    @Override
    public Optional<Landmark> findByExactNormalizedName(String normalizedName) {
        return findSingle(SELECT_COLUMNS + " WHERE name_normalized = ? ORDER BY visibility ASC, id ASC", statement ->
            statement.setString(1, normalizedName));
    }

    @Override
    public Optional<Landmark> findPublicByNormalizedName(String normalizedName) {
        return findSingle(SELECT_COLUMNS + " WHERE visibility = 'PUBLIC' AND name_normalized = ?", statement ->
            statement.setString(1, normalizedName));
    }

    @Override
    public Optional<Landmark> findPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName) {
        return findSingle(
            SELECT_COLUMNS + " WHERE visibility = 'PRIVATE' AND owner_uuid = ? AND name_normalized = ?",
            statement -> {
                statement.setString(1, ownerUuid.toString());
                statement.setString(2, normalizedName);
            }
        );
    }

    @Override
    public List<Landmark> listPublicLandmarks() {
        return findMany(SELECT_COLUMNS + " WHERE visibility = 'PUBLIC' ORDER BY name_normalized ASC, id ASC", statement -> {
        });
    }

    @Override
    public List<Landmark> listOwnerLandmarks(UUID ownerUuid) {
        return findMany(SELECT_COLUMNS + " WHERE owner_uuid = ? ORDER BY name_normalized ASC, id ASC", statement ->
            statement.setString(1, ownerUuid.toString()));
    }

    @Override
    public Optional<Landmark> findByMarkerLocation(String worldName, int x, int y, int z) {
        return findSingle(
            SELECT_COLUMNS + " WHERE marker_world = ? AND marker_x = ? AND marker_y = ? AND marker_z = ?",
            statement -> {
                statement.setString(1, worldName);
                statement.setInt(2, x);
                statement.setInt(3, y);
                statement.setInt(4, z);
            }
        );
    }

    @Override
    public boolean existsPublicByNormalizedName(String normalizedName, Long excludedLandmarkId) {
        return exists(
            "SELECT 1 FROM landmarks WHERE visibility = 'PUBLIC' AND name_normalized = ? AND (? IS NULL OR id <> ?) LIMIT 1",
            statement -> {
                statement.setString(1, normalizedName);
                bindNullableLong(statement, 2, excludedLandmarkId);
                bindNullableLong(statement, 3, excludedLandmarkId);
            }
        );
    }

    @Override
    public boolean existsPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName, Long excludedLandmarkId) {
        return exists(
            "SELECT 1 FROM landmarks WHERE visibility = 'PRIVATE' AND owner_uuid = ? AND name_normalized = ? AND (? IS NULL OR id <> ?) LIMIT 1",
            statement -> {
                statement.setString(1, ownerUuid.toString());
                statement.setString(2, normalizedName);
                bindNullableLong(statement, 3, excludedLandmarkId);
                bindNullableLong(statement, 4, excludedLandmarkId);
            }
        );
    }

    @Override
    public List<Landmark> inspectByNormalizedName(String normalizedName) {
        return findMany(
            SELECT_COLUMNS + " WHERE name_normalized = ? ORDER BY visibility ASC, owner_uuid ASC, id ASC",
            statement -> statement.setString(1, normalizedName)
        );
    }

    private Landmark requireById(long landmarkId) {
        return findById(landmarkId).orElseThrow(() -> new LandmarkNotFoundException(landmarkId));
    }

    private Optional<Landmark> findSingle(String sql, StatementBinder binder) {
        List<Landmark> results = findMany(sql, binder);
        return results.stream().findFirst();
    }

    private List<Landmark> findMany(String sql, StatementBinder binder) {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);

            try (ResultSet resultSet = statement.executeQuery()) {
                List<Landmark> results = new ArrayList<>();
                while (resultSet.next()) {
                    results.add(mapper.map(resultSet));
                }
                return results;
            }
        } catch (SQLException exception) {
            throw new RepositoryException("Unable to execute landmark query.", exception);
        }
    }

    private boolean exists(String sql, StatementBinder binder) {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException exception) {
            throw new RepositoryException("Unable to execute landmark existence query.", exception);
        }
    }

    private void bindLandmarkInsert(PreparedStatement statement, Landmark landmark) throws SQLException {
        statement.setString(1, landmark.ownerUuid().toString());
        statement.setString(2, landmark.worldName());
        statement.setDouble(3, landmark.x());
        statement.setDouble(4, landmark.y());
        statement.setDouble(5, landmark.z());
        statement.setString(6, landmark.originalName());
        statement.setString(7, landmark.normalizedName());
        statement.setString(8, landmark.visibility().name());
        statement.setString(9, landmark.markerWorld());
        statement.setInt(10, landmark.markerX());
        statement.setInt(11, landmark.markerY());
        statement.setInt(12, landmark.markerZ());
        statement.setLong(13, landmark.createdAt().toEpochMilli());
        statement.setLong(14, landmark.updatedAt().toEpochMilli());
        statement.setString(15, landmark.description());
    }

    private RepositoryException translateException(String defaultMessage, LandmarkVisibility visibility, SQLException exception) {
        String message = exception.getMessage() == null ? "" : exception.getMessage();
        if (exception.getErrorCode() == 19 || message.contains("SQLITE_CONSTRAINT")) {
            if (message.contains("uq_landmarks_public_name")) {
                return new DuplicateLandmarkException("A public landmark with that normalized name already exists.", exception);
            }
            if (message.contains("uq_landmarks_private_owner_name")) {
                return new DuplicateLandmarkException("A private landmark with that normalized name already exists for this owner.", exception);
            }
            if (message.contains("uq_landmarks_marker")) {
                return new DuplicateLandmarkException("A landmark is already registered for that marker block.", exception);
            }

            String duplicateMessage = visibility == LandmarkVisibility.PUBLIC
                ? "A public landmark with that normalized name already exists."
                : "A private landmark with that normalized name already exists for this owner.";
            return new DuplicateLandmarkException(duplicateMessage, exception);
        }

        return new RepositoryException(defaultMessage, exception);
    }

    private void bindNullableLong(PreparedStatement statement, int index, Long value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.BIGINT);
        } else {
            statement.setLong(index, value);
        }
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement statement) throws SQLException;
    }
}
