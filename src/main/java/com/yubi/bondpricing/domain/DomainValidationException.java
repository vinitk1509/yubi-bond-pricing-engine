package com.yubi.bondpricing.domain;

/**
 * Exception thrown when financial domain invariants or input validation rules are violated.
 */
public class DomainValidationException extends IllegalArgumentException {

    public DomainValidationException(String message) {
        super(message);
    }
}
