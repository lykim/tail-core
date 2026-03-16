package com.platform.tail.core.organization.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class OrganizationIdTest {

  @Test
  void shouldCreateWithValidUuid() {
    UUID uuid = UUID.fromString("00000000-0000-0000-0000-000000000001");
    OrganizationId id = OrganizationId.of(uuid);
    assertEquals(uuid, id.value());
  }

  @Test
  void shouldRejectNull() {
    assertThrows(NullPointerException.class, () -> OrganizationId.of(null));
  }

  @Test
  void shouldBeEqualByValue() {
    UUID uuid = UUID.fromString("00000000-0000-0000-0000-000000000001");
    assertEquals(OrganizationId.of(uuid), OrganizationId.of(uuid));
  }
}
