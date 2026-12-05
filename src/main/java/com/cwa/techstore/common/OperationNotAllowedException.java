package com.cwa.techstore.common;

/** A business rule refused the operation. The message is safe to show to the user. */
public class OperationNotAllowedException extends RuntimeException {

    public OperationNotAllowedException(String message) {
        super(message);
    }
}
