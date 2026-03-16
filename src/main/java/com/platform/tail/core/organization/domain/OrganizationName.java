package com.platform.tail.core.organization.domain;

import java.util.Objects;

public record OrganizationName(String value) {
  public OrganizationName {
    Objects.requireNonNull(value, "value");
    String trimmed = value.trim();
    if (trimmed.isBlank()) {
      throw new IllegalArgumentException("OrganizationName must not be blank");
    }
    value = trimmed;
  }

  public static OrganizationName of(String value) {
    return new OrganizationName(value);
  }
}
