package com.platform.tail.core.user.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class AuthenticatedUserTest {

  @Test
  void shouldCreateWithValidFields() {
    UserId userId = UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010"));
    Username username = Username.of("admin");

    AuthenticatedUser authUser = new AuthenticatedUser(userId, username);

    assertEquals(userId, authUser.userId());
    assertEquals(username, authUser.username());
  }

  @Test
  void shouldRejectNullUserId() {
    assertThrows(NullPointerException.class, () -> new AuthenticatedUser(null, Username.of("admin")));
  }

  @Test
  void shouldRejectNullUsername() {
    UserId userId = UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010"));
    assertThrows(NullPointerException.class, () -> new AuthenticatedUser(userId, null));
  }
}
