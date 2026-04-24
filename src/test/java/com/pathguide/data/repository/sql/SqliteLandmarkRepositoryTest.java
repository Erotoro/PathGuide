package com.pathguide.data.repository.sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pathguide.data.database.DatabaseSettings;
import com.pathguide.data.database.PathGuideDatabaseManager;
import com.pathguide.data.repository.DatabaseLandmarkRepository;
import com.pathguide.data.repository.DuplicateLandmarkException;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SqliteLandmarkRepositoryTest {

    @TempDir
    Path tempDir;

    private PathGuideDatabaseManager databaseManager;
    private DatabaseLandmarkRepository repository;

    @BeforeEach
    void setUp() throws Exception {
        databaseManager = new PathGuideDatabaseManager(DatabaseSettings.sqlite(tempDir.resolve("pathguide.db")));
        databaseManager.initialize();
        repository = new SqliteLandmarkRepository(databaseManager);
    }

    @AfterEach
    void tearDown() {
        if (databaseManager != null) {
            databaseManager.close();
        }
    }

    @Test
    void repository_create_allFieldsPersisted_includingDescription() {
        UUID owner = UUID.randomUUID();
        Landmark created = repository.create(sampleLandmark("Market", "market", LandmarkVisibility.PUBLIC, owner, 0, "Main trading hub"));

        Landmark loaded = repository.findById(created.requireId()).orElseThrow();

        assertThat(loaded.ownerUuid()).isEqualTo(owner);
        assertThat(loaded.worldName()).isEqualTo("world");
        assertThat(loaded.originalName()).isEqualTo("Market");
        assertThat(loaded.normalizedName()).isEqualTo("market");
        assertThat(loaded.visibility()).isEqualTo(LandmarkVisibility.PUBLIC);
        assertThat(loaded.markerWorld()).isEqualTo("world");
        assertThat(loaded.markerX()).isEqualTo(100);
        assertThat(loaded.markerY()).isEqualTo(64);
        assertThat(loaded.markerZ()).isEqualTo(200);
        assertThat(loaded.description()).isEqualTo("Main trading hub");
    }

    @Test
    void repository_create_nullDescription_storedAsNull() {
        Landmark created = repository.create(sampleLandmark("Spawn", "spawn", LandmarkVisibility.PUBLIC, UUID.randomUUID(), 1, null));

        Landmark loaded = repository.findById(created.requireId()).orElseThrow();

        assertThat(loaded.description()).isNull();
    }

    @Test
    void repository_fetchByName_returnsCorrectLandmark() {
        Landmark expected = repository.create(sampleLandmark("Spawn", "spawn", LandmarkVisibility.PUBLIC, UUID.randomUUID(), 2, null));

        Landmark loaded = repository.findPublicByNormalizedName("spawn").orElseThrow();

        assertThat(loaded.requireId()).isEqualTo(expected.requireId());
        assertThat(loaded.originalName()).isEqualTo("Spawn");
    }

    @Test
    void repository_fetchByName_nonExistent_returnsEmpty() {
        repository.create(sampleLandmark("Spawn", "spawn", LandmarkVisibility.PUBLIC, UUID.randomUUID(), 3, null));

        assertThat(repository.findPublicByNormalizedName("missing")).isEmpty();
    }

    @Test
    void repository_delete_landmarkNoLongerRetrievable() {
        Landmark created = repository.create(sampleLandmark("Spawn", "spawn", LandmarkVisibility.PUBLIC, UUID.randomUUID(), 4, null));

        boolean deleted = repository.delete(created.requireId());

        assertThat(deleted).isTrue();
        assertThat(repository.findById(created.requireId())).isEmpty();
    }

    @Test
    void repository_rename_updatesName() {
        Landmark created = repository.create(sampleLandmark("Alpha", "alpha", LandmarkVisibility.PRIVATE, UUID.randomUUID(), 5, null));

        Landmark renamed = repository.rename(created.requireId(), "Bravo", "bravo", Instant.now().truncatedTo(ChronoUnit.MILLIS));

        assertThat(renamed.originalName()).isEqualTo("Bravo");
        assertThat(renamed.normalizedName()).isEqualTo("bravo");
        assertThat(repository.findByExactNormalizedName("bravo")).isPresent();
    }

    @Test
    void repository_changeVisibility_updatesVisibility() {
        Landmark created = repository.create(sampleLandmark("Alpha", "alpha", LandmarkVisibility.PRIVATE, UUID.randomUUID(), 6, null));

        Landmark updated = repository.updateVisibility(created.requireId(), LandmarkVisibility.PUBLIC, Instant.now().truncatedTo(ChronoUnit.MILLIS));

        assertThat(updated.visibility()).isEqualTo(LandmarkVisibility.PUBLIC);
        assertThat(repository.findById(created.requireId()).orElseThrow().visibility()).isEqualTo(LandmarkVisibility.PUBLIC);
    }

    @Test
    void repository_listPublic_returnsOnlyPublicLandmarks() {
        Landmark publicOne = repository.create(sampleLandmark("PublicOne", "publicone", LandmarkVisibility.PUBLIC, UUID.randomUUID(), 7, null));
        Landmark publicTwo = repository.create(sampleLandmark("PublicTwo", "publictwo", LandmarkVisibility.PUBLIC, UUID.randomUUID(), 8, null));
        repository.create(sampleLandmark("PrivateOne", "privateone", LandmarkVisibility.PRIVATE, UUID.randomUUID(), 9, null));

        assertThat(repository.listPublicLandmarks())
            .extracting(Landmark::requireId)
            .containsExactly(publicOne.requireId(), publicTwo.requireId());
    }

    @Test
    void repository_listOwner_returnsOnlyThatOwnersLandmarks() {
        UUID owner = UUID.randomUUID();
        Landmark ownedPublic = repository.create(sampleLandmark("OwnedPublic", "ownedpublic", LandmarkVisibility.PUBLIC, owner, 10, null));
        Landmark ownedPrivate = repository.create(sampleLandmark("OwnedPrivate", "ownedprivate", LandmarkVisibility.PRIVATE, owner, 11, null));
        repository.create(sampleLandmark("Other", "other", LandmarkVisibility.PUBLIC, UUID.randomUUID(), 12, null));

        assertThat(repository.listOwnerLandmarks(owner))
            .extracting(Landmark::requireId)
            .containsExactly(ownedPrivate.requireId(), ownedPublic.requireId());
    }

    @Test
    void repository_duplicatePublicName_throwsOrReturnsError() {
        repository.create(sampleLandmark("Spawn", "spawn", LandmarkVisibility.PUBLIC, UUID.randomUUID(), 13, null));

        assertThatThrownBy(() -> repository.create(sampleLandmark("SPAWN", "spawn", LandmarkVisibility.PUBLIC, UUID.randomUUID(), 14, null)))
            .isInstanceOf(DuplicateLandmarkException.class);
    }

    private Landmark sampleLandmark(
        String originalName,
        String normalizedName,
        LandmarkVisibility visibility,
        UUID ownerUuid,
        int coordinateOffset,
        String description
    ) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        return Landmark.newLandmark(
            ownerUuid,
            "world",
            100.5D + coordinateOffset,
            64.0D,
            200.5D + coordinateOffset,
            originalName,
            normalizedName,
            visibility,
            "world",
            100 + coordinateOffset,
            64,
            200 + coordinateOffset,
            now,
            now,
            description
        );
    }
}
