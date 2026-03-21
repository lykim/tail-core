package com.platform.tail.core.organization.application.query;

public enum OrganizationSortField {
  NAME, CODE, TYPE, STATUS;

  public static OrganizationSortField fromString(String value) {
    if (value == null || value.isBlank()) {
      return NAME;
    }
    try {
      return valueOf(value.toUpperCase());
    } catch (IllegalArgumentException e) {
      return NAME;
    }
  }
}
