package com.platform.tail.core.user.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class UsernameTest {

  @Test
  void shouldCreateWithValidValue() {
    Username username = Username.of("admin");
    assertEquals("admin", username.value());
  }

  @Test
  void shouldTrimWhitespace() {
    Username username = Username.of("  admin  ");
    assertEquals("admin", username.value());
  }

  @Test
  void shouldRejectNull() {
    assertThrows(NullPointerException.class, () -> Username.of(null));
  }

  @Test
  void shouldRejectBlank() {
    assertThrows(IllegalArgumentException.class, () -> Username.of(""));
  }

  @Test
  void shouldRejectWhitespaceOnly() {
    assertThrows(IllegalArgumentException.class, () -> Username.of("   "));
  }

  @Test
  void shouldBeEqualByValue() {
    assertEquals(Username.of("admin"), Username.of("admin"));
  }
}
