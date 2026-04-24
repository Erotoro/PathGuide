package com.pathguide.landmark.service;

public enum LandmarkValidationStatus {
    VALID,
    EMPTY,
    TOO_SHORT,
    TOO_LONG,
    TOO_MANY_WORDS,
    WORD_TOO_LONG,
    INVALID_CHARACTERS,
    RESERVED,
    EXACT_BLOCKED,
    CONTAINS_BLOCKED,
    DUPLICATE_PUBLIC,
    DUPLICATE_PRIVATE;

    public String messageKey() {
        return switch (this) {
            case VALID -> throw new IllegalStateException("Valid status does not have an error message key.");
            case EMPTY -> "landmark.validation.empty";
            case TOO_SHORT -> "landmark.validation.too-short";
            case TOO_LONG -> "landmark.validation.too-long";
            case TOO_MANY_WORDS -> "landmark.validation.too-many-words";
            case WORD_TOO_LONG -> "landmark.validation.word-too-long";
            case INVALID_CHARACTERS -> "landmark.validation.invalid-characters";
            case RESERVED -> "landmark.validation.reserved";
            case EXACT_BLOCKED -> "landmark.validation.exact-blocked";
            case CONTAINS_BLOCKED -> "landmark.validation.contains-blocked";
            case DUPLICATE_PUBLIC -> "landmark.validation.duplicate-public";
            case DUPLICATE_PRIVATE -> "landmark.validation.duplicate-private";
        };
    }
}
