package com.pathguide.data.repository.sql;

import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.OptionalLong;
import java.util.UUID;

public final class JdbcLandmarkMapper {

    public Landmark map(ResultSet resultSet) throws SQLException {
        return new Landmark(
            OptionalLong.of(resultSet.getLong("id")),
            UUID.fromString(resultSet.getString("owner_uuid")),
            resultSet.getString("world_name"),
            resultSet.getDouble("x"),
            resultSet.getDouble("y"),
            resultSet.getDouble("z"),
            resultSet.getString("name_original"),
            resultSet.getString("name_normalized"),
            LandmarkVisibility.valueOf(resultSet.getString("visibility")),
            resultSet.getString("marker_world"),
            resultSet.getInt("marker_x"),
            resultSet.getInt("marker_y"),
            resultSet.getInt("marker_z"),
            Instant.ofEpochMilli(resultSet.getLong("created_at")),
            Instant.ofEpochMilli(resultSet.getLong("updated_at")),
            resultSet.getString("description")
        );
    }
}
