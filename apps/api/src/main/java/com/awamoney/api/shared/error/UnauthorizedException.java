// Exception mapped to HTTP 401 for missing, invalid, or expired authentication.
package com.awamoney.api.shared.error;

import org.springframework.http.HttpStatus;

/**
 * Thrown when authentication is required or credentials/tokens are invalid.
 */
public class UnauthorizedException extends ApiException {

    public UnauthorizedException(String errorCode, String message) {
        super(HttpStatus.UNAUTHORIZED, errorCode, message);
    }
}
