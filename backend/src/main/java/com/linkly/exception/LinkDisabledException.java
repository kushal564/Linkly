package com.linkly.exception;

import org.springframework.http.HttpStatus;

public class LinkDisabledException extends ApiException {
    public LinkDisabledException(String message) {
        super(HttpStatus.GONE, message);
    }
}
