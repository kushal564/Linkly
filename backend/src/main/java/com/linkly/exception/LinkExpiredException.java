package com.linkly.exception;

import org.springframework.http.HttpStatus;

public class LinkExpiredException extends ApiException {
    public LinkExpiredException(String message) {
        super(HttpStatus.GONE, message);
    }
}
