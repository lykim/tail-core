package com.platform.tail.core.user.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class UserTest {

  @Test
  void shouldCreateWithValidFields() {
    UserId id = UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010"));
    Username username = Username.of("admin");
    PasswordHash hash = PasswordHash.of("HASH");

    User user = new User(id, username, hash, UserStatus.ACTIVE);

    assertEquals(id, user.id());
    assertEquals(username, user.username());
    assertEquals(hash, user.passwordHash());
    assertEquals(UserStatus.ACTIVE, user.status());
  }

  @Test
  void shouldRejectNullId() {
    assertThrows(NullPointerException.class, () -> new User(
        null, Username.of("admin"), PasswordHash.of("HASH"), UserStatus.ACTIVE
    ));
  }

  @Test
  void shouldRejectNullUsername() {
    assertThrows(NullPointerException.class, () -> new User(
        UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010")),
        null, PasswordHash.of("HASH"), UserStatus.ACTIVE
    ));
  }

  @Test
  void shouldRejectNullPasswordHash() {
    assertThrows(NullPointerException.class, () -> new User(
        UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010")),
        Username.of("admin"), null, UserStatus.ACTIVE
    ));
  }

  @Test
  void shouldRejectNullStatus() {
    assertThrows(NullPointerException.class, () -> new User(
        UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010")),
        Username.of("admin"), PasswordHash.of("HASH"), null
    ));
  }
}
