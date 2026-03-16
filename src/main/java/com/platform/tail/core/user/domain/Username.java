package com.platform.tail.core.user.domain;

import java.util.Objects;

public record Username(String value) {
  public Username {
    Objects.requireNonNull(value, "value");
    String trimmed = value.trim();
    if (trimmed.isBlank()) {
      throw new IllegalArgumentException("Username must not be blank");
    }
    value = trimmed;
  }

  public static Username of(String value) {
    return new Username(value);
  }
}
