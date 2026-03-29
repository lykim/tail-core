package com.platform.tail.core.audit.application.query;

public enum AuditTrailSortField {
  TIMESTAMP,
  ACTION,
  TARGET_TYPE;

  public static AuditTrailSortField fromString(String value) {
    if (value == null || value.isBlank()) {
      return TIMESTAMP;
    }
    try {
      return valueOf(value.toUpperCase());
    } catch (IllegalArgumentException e) {
      return TIMESTAMP;
    }
  }
}
