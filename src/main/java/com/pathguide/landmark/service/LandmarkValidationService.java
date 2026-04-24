package com.pathguide.landmark.service;

import com.pathguide.data.repository.DatabaseLandmarkRepository;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import com.pathguide.landmark.name.LandmarkNameNormalizer;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

public final class LandmarkValidationService {

    private final LandmarkNameNormalizer normalizer;
    private final WordFilterService wordFilterService;
    private final DatabaseLandmarkRepository repository;
    private final LandmarkRules rules;
    private final Pattern allowedCharactersPattern;

    public LandmarkValidationService(
        LandmarkNameNormalizer normalizer,
        WordFilterService wordFilterService,
        DatabaseLandmarkRepository repository,
        LandmarkRules rules
    ) {
        this.normalizer = Objects.requireNonNull(normalizer, "normalizer");
        this.wordFilterService = Objects.requireNonNull(wordFilterService, "wordFilterService");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.allowedCharactersPattern = rules.allowedCharactersPattern();
    }

    public LandmarkValidationResult validateForCreate(UUID ownerUuid, String rawName, LandmarkVisibility visibility) {
        return validate(ownerUuid, rawName, visibility, null);
    }

    public LandmarkValidationResult validateForRename(Landmark landmark, String rawName, LandmarkVisibility targetVisibility) {
        return validate(landmark.ownerUuid(), rawName, targetVisibility, landmark.requireId());
    }

    public LandmarkValidationResult validateForVisibilityChange(Landmark landmark, LandmarkVisibility targetVisibility) {
        String normalizedName = landmark.normalizedName();
        boolean duplicate = targetVisibility == LandmarkVisibility.PUBLIC
            ? repository.existsPublicByNormalizedName(normalizedName, landmark.requireId())
            : repository.existsPrivateByOwnerAndNormalizedName(landmark.ownerUuid(), normalizedName, landmark.requireId());
        if (duplicate) {
            return LandmarkValidationResult.invalid(
                targetVisibility == LandmarkVisibility.PUBLIC
                    ? LandmarkValidationStatus.DUPLICATE_PUBLIC
                    : LandmarkValidationStatus.DUPLICATE_PRIVATE
            );
        }

        return LandmarkValidationResult.valid(normalizedName);
    }

    public LandmarkRules rules() {
        return rules;
    }

    private LandmarkValidationResult validate(UUID ownerUuid, String rawName, LandmarkVisibility visibility, Long excludedId) {
        String trimmed = rawName == null ? "" : rawName.trim();
        if (trimmed.isEmpty()) {
            return LandmarkValidationResult.invalid(LandmarkValidationStatus.EMPTY);
        }
        if (trimmed.length() < rules.minLength()) {
            return LandmarkValidationResult.invalid(LandmarkValidationStatus.TOO_SHORT);
        }
        if (trimmed.length() > rules.maxLength()) {
            return LandmarkValidationResult.invalid(LandmarkValidationStatus.TOO_LONG);
        }

        String[] words = trimmed.split("\\s+");
        if (words.length > rules.maxWords()) {
            return LandmarkValidationResult.invalid(LandmarkValidationStatus.TOO_MANY_WORDS);
        }
        for (String word : words) {
            if (word.length() > rules.maxWordLength()) {
                return LandmarkValidationResult.invalid(LandmarkValidationStatus.WORD_TOO_LONG);
            }
        }

        if (!allowedCharactersPattern.matcher(trimmed).matches()) {
            return LandmarkValidationResult.invalid(LandmarkValidationStatus.INVALID_CHARACTERS);
        }

        NameFilterResult filterResult = wordFilterService.evaluate(trimmed);
        if (filterResult.status() != NameFilterStatus.ALLOWED) {
            return switch (filterResult.status()) {
                case RESERVED -> LandmarkValidationResult.invalid(LandmarkValidationStatus.RESERVED, filterResult.matchedTerm().orElse(null));
                case EXACT_BLOCKED -> LandmarkValidationResult.invalid(LandmarkValidationStatus.EXACT_BLOCKED, filterResult.matchedTerm().orElse(null));
                case CONTAINS_BLOCKED -> LandmarkValidationResult.invalid(LandmarkValidationStatus.CONTAINS_BLOCKED, filterResult.matchedTerm().orElse(null));
                case ALLOWED -> throw new IllegalStateException("Unexpected allowed status.");
            };
        }

        String normalizedName = normalizer.normalizeForLookup(trimmed);
        boolean duplicate = visibility == LandmarkVisibility.PUBLIC
            ? repository.existsPublicByNormalizedName(normalizedName, excludedId)
            : repository.existsPrivateByOwnerAndNormalizedName(ownerUuid, normalizedName, excludedId);
        if (duplicate) {
            return LandmarkValidationResult.invalid(
                visibility == LandmarkVisibility.PUBLIC ? LandmarkValidationStatus.DUPLICATE_PUBLIC : LandmarkValidationStatus.DUPLICATE_PRIVATE
            );
        }

        return LandmarkValidationResult.valid(normalizedName);
    }
}
