package com.platform.tail.core.organization.application.query;

import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record ViewOrganizationDetailQuery(OrganizationId organizationId, AuthenticatedUser actor) {
  public ViewOrganizationDetailQuery {
    Objects.requireNonNull(organizationId, "organizationId");
    Objects.requireNonNull(actor, "actor");
  }
}
