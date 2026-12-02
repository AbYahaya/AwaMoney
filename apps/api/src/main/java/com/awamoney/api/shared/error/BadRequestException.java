// Exception mapped to HTTP 400 for domain validation failures beyond bean annotations.
package com.awamoney.api.shared.error;

import org.springframework.http.HttpStatus;

/**
 * Thrown when request business rules fail validation beyond bean annotations.
 */
public class BadRequestException extends ApiException {

    public BadRequestException(String errorCode, String message) {
        super(HttpStatus.BAD_REQUEST, errorCode, message);
    }
}
