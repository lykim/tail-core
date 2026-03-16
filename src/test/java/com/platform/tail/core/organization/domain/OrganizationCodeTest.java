package com.platform.tail.core.organization.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class OrganizationCodeTest {

  @Test
  void shouldCreateWithValidValue() {
    OrganizationCode code = OrganizationCode.of("MCH-ALPHA");
    assertEquals("MCH-ALPHA", code.value());
  }

  @Test
  void shouldTrimWhitespace() {
    OrganizationCode code = OrganizationCode.of("  MCH-ALPHA  ");
    assertEquals("MCH-ALPHA", code.value());
  }

  @Test
  void shouldRejectNull() {
    assertThrows(NullPointerException.class, () -> OrganizationCode.of(null));
  }

  @Test
  void shouldRejectBlank() {
    assertThrows(IllegalArgumentException.class, () -> OrganizationCode.of(""));
  }

  @Test
  void shouldRejectWhitespaceOnly() {
    assertThrows(IllegalArgumentException.class, () -> OrganizationCode.of("   "));
  }

  @Test
  void shouldBeEqualByValue() {
    assertEquals(OrganizationCode.of("MCH-A"), OrganizationCode.of("MCH-A"));
  }
}
