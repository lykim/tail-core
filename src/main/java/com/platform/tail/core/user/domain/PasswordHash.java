package com.platform.tail.core.user.domain;

import java.util.Objects;

public record PasswordHash(String value) {
  public PasswordHash {
    Objects.requireNonNull(value, "value");
    String trimmed = value.trim();
    if (trimmed.isBlank()) {
      throw new IllegalArgumentException("PasswordHash must not be blank");
    }
    value = trimmed;
  }

  public static PasswordHash of(String value) {
    return new PasswordHash(value);
  }
}
