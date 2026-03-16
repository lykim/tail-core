package com.platform.tail.core.organization.application.query;

import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record ViewOrganizationHierarchyQuery(
    OrganizationId rootOrganizationId,
    AuthenticatedUser actor
) {
  public ViewOrganizationHierarchyQuery {
    Objects.requireNonNull(actor, "actor");
  }
}
