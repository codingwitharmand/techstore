package com.cwa.techstore.common;

import lombok.Getter;

/** A submitted value conflicts with existing data (e.g. a username already taken). */
@Getter
public class FieldConflictException extends RuntimeException {

    private final String field;

    public FieldConflictException(String field, String message) {
        super(message);
        this.field = field;
    }
}
