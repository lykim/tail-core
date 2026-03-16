package com.platform.tail.core.player.application.query;

import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record ViewPlayersByOrganizationQuery(
    OrganizationId organizationId,
    AuthenticatedUser actor
) {
  public ViewPlayersByOrganizationQuery {
    Objects.requireNonNull(organizationId, "organizationId");
    Objects.requireNonNull(actor, "actor");
  }
}
