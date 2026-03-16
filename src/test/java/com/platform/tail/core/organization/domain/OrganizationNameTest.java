package com.platform.tail.core.organization.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class OrganizationNameTest {

  @Test
  void shouldCreateWithValidValue() {
    OrganizationName name = OrganizationName.of("Merchant Alpha");
    assertEquals("Merchant Alpha", name.value());
  }

  @Test
  void shouldTrimWhitespace() {
    OrganizationName name = OrganizationName.of("  Merchant Alpha  ");
    assertEquals("Merchant Alpha", name.value());
  }

  @Test
  void shouldRejectNull() {
    assertThrows(NullPointerException.class, () -> OrganizationName.of(null));
  }

  @Test
  void shouldRejectBlank() {
    assertThrows(IllegalArgumentException.class, () -> OrganizationName.of(""));
  }

  @Test
  void shouldRejectWhitespaceOnly() {
    assertThrows(IllegalArgumentException.class, () -> OrganizationName.of("   "));
  }

  @Test
  void shouldBeEqualByValue() {
    assertEquals(OrganizationName.of("Platform"), OrganizationName.of("Platform"));
  }
}
