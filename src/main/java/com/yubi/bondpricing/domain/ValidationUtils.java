package com.yubi.bondpricing.domain;

import java.math.BigDecimal;
import java.util.Collection;

/**
 * Shared validation helpers for immutable domain objects.
 */
public final class ValidationUtils {

    private ValidationUtils() {
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException(fieldName + " must not be null or blank");
        }
        return value;
    }

    public static <T> T requireNonNull(T value, String fieldName) {
        if (value == null) {
            throw new DomainValidationException(fieldName + " must not be null");
        }
        return value;
    }

    public static BigDecimal requirePositive(BigDecimal value, String fieldName) {
        requireNonNull(value, fieldName);
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new DomainValidationException(fieldName + " must be strictly positive, got: " + value);
        }
        return value;
    }

    public static BigDecimal requireNonNegative(BigDecimal value, String fieldName) {
        requireNonNull(value, fieldName);
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainValidationException(fieldName + " must be non-negative, got: " + value);
        }
        return value;
    }

    public static <T extends Collection<?>> T requireNonEmpty(T collection, String fieldName) {
        requireNonNull(collection, fieldName);
        if (collection.isEmpty()) {
            throw new DomainValidationException(fieldName + " must not be empty");
        }
        return collection;
    }
}
