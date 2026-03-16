package com.platform.tail.core.organization.application.exception;

import com.platform.tail.core.organization.domain.OrganizationId;

import java.util.Objects;

public final class OrganizationNotFoundException extends RuntimeException {
  public OrganizationNotFoundException(OrganizationId organizationId) {
    super("Organization not found: " + Objects.requireNonNull(organizationId, "organizationId").value());
  }
}
