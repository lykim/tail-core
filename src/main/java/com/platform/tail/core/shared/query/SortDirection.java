package com.platform.tail.core.shared.query;

public enum SortDirection {
  ASC, DESC;

  public static SortDirection fromString(String value) {
    if (value == null || value.isBlank()) {
      return ASC;
    }
    try {
      return valueOf(value.toUpperCase());
    } catch (IllegalArgumentException e) {
      return ASC;
    }
  }
}
