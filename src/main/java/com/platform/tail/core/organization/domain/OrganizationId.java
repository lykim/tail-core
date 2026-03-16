package com.platform.tail.core.organization.domain;

import java.util.Objects;
import java.util.UUID;

public record OrganizationId(UUID value) {
  public OrganizationId {
    Objects.requireNonNull(value, "value");
  }

  public static OrganizationId of(UUID value) {
    return new OrganizationId(value);
  }
}
