// Exception mapped to HTTP 403 when an authenticated user lacks organization or role permission.
package com.awamoney.api.shared.error;

import org.springframework.http.HttpStatus;

/**
 * Thrown when an authenticated caller lacks permission for the requested action or organization.
 */
public class ForbiddenException extends ApiException {

    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, "FORBIDDEN", message);
    }
}
