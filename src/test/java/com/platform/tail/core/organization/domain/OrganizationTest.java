package com.platform.tail.core.organization.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class OrganizationTest {

  private static final OrganizationId PLATFORM_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000001"));
  private static final OrganizationId MERCHANT_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000002"));

  @Test
  void shouldCreatePlatformWithoutParent() {
    Organization platform = new Organization(
        PLATFORM_ID,
        OrganizationType.PLATFORM,
        null,
        OrganizationName.of("Platform"),
        OrganizationCode.of("PLATFORM"),
        OrganizationStatus.ACTIVE
    );

    assertEquals(OrganizationType.PLATFORM, platform.type());
    assertNull(platform.parentId());
  }

  @Test
  void shouldRejectPlatformWithParent() {
    assertThrows(IllegalArgumentException.class, () -> new Organization(
        PLATFORM_ID,
        OrganizationType.PLATFORM,
        MERCHANT_ID,
        OrganizationName.of("Platform"),
        OrganizationCode.of("PLATFORM"),
        OrganizationStatus.ACTIVE
    ));
  }

  @Test
  void shouldCreateMerchantWithParent() {
    Organization merchant = new Organization(
        MERCHANT_ID,
        OrganizationType.MERCHANT,
        PLATFORM_ID,
        OrganizationName.of("Merchant A"),
        OrganizationCode.of("M-A"),
        OrganizationStatus.ACTIVE
    );

    assertEquals(OrganizationType.MERCHANT, merchant.type());
    assertEquals(PLATFORM_ID, merchant.parentId());
  }

  @Test
  void shouldRejectMerchantWithoutParent() {
    assertThrows(IllegalArgumentException.class, () -> new Organization(
        MERCHANT_ID,
        OrganizationType.MERCHANT,
        null,
        OrganizationName.of("Merchant A"),
        OrganizationCode.of("M-A"),
        OrganizationStatus.ACTIVE
    ));
  }

  @Test
  void shouldCreateAgentWithParent() {
    OrganizationId agentId = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000003"));

    Organization agent = new Organization(
        agentId,
        OrganizationType.AGENT,
        MERCHANT_ID,
        OrganizationName.of("Agent One"),
        OrganizationCode.of("AGT-1"),
        OrganizationStatus.ACTIVE
    );

    assertEquals(OrganizationType.AGENT, agent.type());
    assertEquals(MERCHANT_ID, agent.parentId());
  }

  @Test
  void shouldRejectAgentWithoutParent() {
    OrganizationId agentId = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000003"));

    assertThrows(IllegalArgumentException.class, () -> new Organization(
        agentId,
        OrganizationType.AGENT,
        null,
        OrganizationName.of("Agent One"),
        OrganizationCode.of("AGT-1"),
        OrganizationStatus.ACTIVE
    ));
  }

  @Test
  void shouldRejectNullId() {
    assertThrows(NullPointerException.class, () -> new Organization(
        null,
        OrganizationType.PLATFORM,
        null,
        OrganizationName.of("Platform"),
        OrganizationCode.of("PLATFORM"),
        OrganizationStatus.ACTIVE
    ));
  }

  @Test
  void shouldRejectNullType() {
    assertThrows(NullPointerException.class, () -> new Organization(
        PLATFORM_ID,
        null,
        null,
        OrganizationName.of("Platform"),
        OrganizationCode.of("PLATFORM"),
        OrganizationStatus.ACTIVE
    ));
  }

  @Test
  void shouldRejectNullName() {
    assertThrows(NullPointerException.class, () -> new Organization(
        PLATFORM_ID,
        OrganizationType.PLATFORM,
        null,
        null,
        OrganizationCode.of("PLATFORM"),
        OrganizationStatus.ACTIVE
    ));
  }

  @Test
  void shouldRejectNullCode() {
    assertThrows(NullPointerException.class, () -> new Organization(
        PLATFORM_ID,
        OrganizationType.PLATFORM,
        null,
        OrganizationName.of("Platform"),
        null,
        OrganizationStatus.ACTIVE
    ));
  }

  @Test
  void shouldRejectNullStatus() {
    assertThrows(NullPointerException.class, () -> new Organization(
        PLATFORM_ID,
        OrganizationType.PLATFORM,
        null,
        OrganizationName.of("Platform"),
        OrganizationCode.of("PLATFORM"),
        null
    ));
  }
}
