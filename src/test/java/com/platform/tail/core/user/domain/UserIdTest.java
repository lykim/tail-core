package com.platform.tail.core.user.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class UserIdTest {

  @Test
  void shouldCreateWithValidUuid() {
    UUID uuid = UUID.fromString("00000000-0000-0000-0000-000000000010");
    UserId id = UserId.of(uuid);
    assertEquals(uuid, id.value());
  }

  @Test
  void shouldRejectNull() {
    assertThrows(NullPointerException.class, () -> UserId.of(null));
  }

  @Test
  void shouldBeEqualByValue() {
    UUID uuid = UUID.fromString("00000000-0000-0000-0000-000000000010");
    assertEquals(UserId.of(uuid), UserId.of(uuid));
  }
}
