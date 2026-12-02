// Base runtime exception carrying HTTP status and machine-readable error code for API errors.
package com.awamoney.api.shared.error;

import org.springframework.http.HttpStatus;

/**
 * Base exception for domain and application errors mapped to RFC 9457 ProblemDetail responses.
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;

    protected ApiException(HttpStatus status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
