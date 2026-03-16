package com.platform.tail.core.organization.domain;

import java.util.Objects;

public record OrganizationCode(String value) {
  public OrganizationCode {
    Objects.requireNonNull(value, "value");
    String trimmed = value.trim();
    if (trimmed.isBlank()) {
      throw new IllegalArgumentException("OrganizationCode must not be blank");
    }
    value = trimmed;
  }

  public static OrganizationCode of(String value) {
    return new OrganizationCode(value);
  }
}
