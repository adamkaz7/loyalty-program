package com.adamkaz7.loyaltyprogram.exception;

import org.springframework.http.HttpStatus;

public class InsufficientPointsException extends LoyaltyException {
    public InsufficientPointsException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
