// Exception mapped to HTTP 404 when a requested domain entity cannot be found.
package com.awamoney.api.shared.error;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a requested domain resource does not exist or is not visible to the caller.
 */
public class ResourceNotFoundException extends ApiException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", message);
    }
}
