package com.adamkaz7.loyaltyprogram.exception;

import org.springframework.http.HttpStatus;

public class ForbiddenException extends LoyaltyException {
    public ForbiddenException(String message) {
        super(message, HttpStatus.FORBIDDEN);
    }
}
