// Exception mapped to HTTP 409 for duplicate resources or state/idempotency conflicts.
package com.awamoney.api.shared.error;

import org.springframework.http.HttpStatus;

/**
 * Thrown when an operation conflicts with current state or idempotency constraints.
 */
public class ConflictException extends ApiException {

    public ConflictException(String errorCode, String message) {
        super(HttpStatus.CONFLICT, errorCode, message);
    }
}
