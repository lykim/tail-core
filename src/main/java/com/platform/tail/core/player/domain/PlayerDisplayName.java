package com.platform.tail.core.player.domain;

import java.util.Objects;

public record PlayerDisplayName(String value) {
  public PlayerDisplayName {
    Objects.requireNonNull(value, "value");
    if (value.isBlank()) {
      throw new IllegalArgumentException("PlayerDisplayName cannot be blank");
    }
  }

  public static PlayerDisplayName of(String value) {
    return new PlayerDisplayName(value);
  }
}
