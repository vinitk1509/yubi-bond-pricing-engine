package com.yubi.bondpricing.domain;

/**
 * Supported stub period handling when issue-to-maturity does not divide into exact regular periods.
 */
public enum StubType {
    NONE,
    SHORT_FIRST,
    LONG_FIRST,
    SHORT_FINAL,
    LONG_FINAL
}
