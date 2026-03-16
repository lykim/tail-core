package com.platform.tail.core.player.domain;

import java.util.Objects;

public record PlayerCode(String value) {
  public PlayerCode {
    Objects.requireNonNull(value, "value");
    if (value.isBlank()) {
      throw new IllegalArgumentException("PlayerCode cannot be blank");
    }
  }

  public static PlayerCode of(String value) {
    return new PlayerCode(value);
  }
}
