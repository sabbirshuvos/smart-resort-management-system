package com.srms.common.exception;

/**
 * Thrown when a request is valid but breaks a business rule
 * (for example, booking a room that is already taken). Controllers catch it and
 * show the message to the user. Fuller handling arrives with the booking phase.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
