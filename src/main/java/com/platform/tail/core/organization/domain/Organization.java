package com.platform.tail.core.organization.domain;

import java.util.Objects;

public final class Organization {
  private final OrganizationId id;
  private final OrganizationType type;
  private final OrganizationId parentId;
  private final OrganizationName name;
  private final OrganizationCode code;
  private final OrganizationStatus status;

  // ─────────────────────────────────────────────────────────────────────────────
  // Factory: Rehydrate from persistence (no validation, data trusted)
  // ─────────────────────────────────────────────────────────────────────────────

  public static Organization rehydrate(
      OrganizationId id,
      OrganizationType type,
      OrganizationId parentId,
      OrganizationName name,
      OrganizationCode code,
      OrganizationStatus status
  ) {
    return new Organization(id, type, parentId, name, code, status, false);
  }

  // ─────────────────────────────────────────────────────────────────────────────
  // Constructor: Create with full validation (for new entities)
  // ─────────────────────────────────────────────────────────────────────────────

  public Organization(
      OrganizationId id,
      OrganizationType type,
      OrganizationId parentId,
      OrganizationName name,
      OrganizationCode code,
      OrganizationStatus status
  ) {
    this(id, type, parentId, name, code, status, true);
  }

  private Organization(
      OrganizationId id,
      OrganizationType type,
      OrganizationId parentId,
      OrganizationName name,
      OrganizationCode code,
      OrganizationStatus status,
      boolean validate
  ) {
    this.id = Objects.requireNonNull(id, "id");
    this.type = Objects.requireNonNull(type, "type");
    this.name = Objects.requireNonNull(name, "name");
    this.code = Objects.requireNonNull(code, "code");
    this.status = Objects.requireNonNull(status, "status");

    if (validate) {
      if (type == OrganizationType.PLATFORM && parentId != null) {
        throw new IllegalArgumentException("Platform organization must not have a parent");
      }
      if (type != OrganizationType.PLATFORM && parentId == null) {
        throw new IllegalArgumentException("Non-platform organization must have a parent");
      }
    }
    this.parentId = parentId;
  }

  // ─────────────────────────────────────────────────────────────────────────────
  // Domain Methods: Immutable state changes
  // ─────────────────────────────────────────────────────────────────────────────

  public Organization withStatus(OrganizationStatus newStatus) {
    if (this.type == OrganizationType.PLATFORM) {
      throw new IllegalStateException("Cannot change status of platform organization");
    }
    return rehydrate(id, type, parentId, name, code, newStatus);
  }

  public Organization withName(OrganizationName newName) {
    return rehydrate(id, type, parentId, newName, code, status);
  }

  public OrganizationId id() {
    return id;
  }

  public OrganizationType type() {
    return type;
  }

  public OrganizationId parentId() {
    return parentId;
  }

  public OrganizationName name() {
    return name;
  }

  public OrganizationCode code() {
    return code;
  }

  public OrganizationStatus status() {
    return status;
  }

  @Override
  public boolean equals(Object o) {
    return o instanceof Organization that && id.equals(that.id);
  }

  @Override
  public int hashCode() {
    return id.hashCode();
  }
}
