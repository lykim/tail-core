package com.platform.tail.core.player.domain;

import java.util.Objects;

public record PlayerUsername(String value) {
  public PlayerUsername {
    Objects.requireNonNull(value, "value");
    if (value.isBlank()) {
      throw new IllegalArgumentException("PlayerUsername cannot be blank");
    }
  }

  public static PlayerUsername of(String value) {
    return new PlayerUsername(value);
  }
}
