package com.platform.tail.core.user.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class PasswordHashTest {

  @Test
  void shouldCreateWithValidValue() {
    PasswordHash hash = PasswordHash.of("$2a$10$abc123");
    assertEquals("$2a$10$abc123", hash.value());
  }

  @Test
  void shouldTrimWhitespace() {
    PasswordHash hash = PasswordHash.of("  HASH  ");
    assertEquals("HASH", hash.value());
  }

  @Test
  void shouldRejectNull() {
    assertThrows(NullPointerException.class, () -> PasswordHash.of(null));
  }

  @Test
  void shouldRejectBlank() {
    assertThrows(IllegalArgumentException.class, () -> PasswordHash.of(""));
  }

  @Test
  void shouldRejectWhitespaceOnly() {
    assertThrows(IllegalArgumentException.class, () -> PasswordHash.of("   "));
  }
}
