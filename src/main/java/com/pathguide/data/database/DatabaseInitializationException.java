package com.pathguide.data.database;

public final class DatabaseInitializationException extends RuntimeException {

    public DatabaseInitializationException(String message, Throwable cause) {
        super(message, cause);
    }

    public DatabaseInitializationException(String message) {
        super(message);
    }
}
