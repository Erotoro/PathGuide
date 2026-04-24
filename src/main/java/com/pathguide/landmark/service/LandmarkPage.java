package com.pathguide.landmark.service;

import com.pathguide.landmark.model.Landmark;
import java.util.List;

public record LandmarkPage(
    List<Landmark> entries,
    int page,
    int totalPages,
    int totalEntries
) {
}
