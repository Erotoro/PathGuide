package com.pathguide.data.repository;

public final class LandmarkNotFoundException extends RepositoryException {

    public LandmarkNotFoundException(long landmarkId) {
        super("Landmark " + landmarkId + " was not found.");
    }
}
