package com.yubi.bondpricing.domain;

/**
 * Supported day-count fraction conventions.
 * Each enum constant has a complete implementation in DayCountCalculator.
 */
public enum DayCountConvention {
    ACT_ACT_ISDA,
    ACT_360,
    ACT_365F,
    THIRTY_360_US
}
