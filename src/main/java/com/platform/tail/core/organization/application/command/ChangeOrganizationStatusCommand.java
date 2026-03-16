package com.platform.tail.core.organization.application.command;

import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationStatus;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record ChangeOrganizationStatusCommand(
    OrganizationId organizationId,
    OrganizationStatus targetStatus,
    AuthenticatedUser actor
) {
  public ChangeOrganizationStatusCommand {
    Objects.requireNonNull(organizationId, "organizationId");
    Objects.requireNonNull(targetStatus, "targetStatus");
    Objects.requireNonNull(actor, "actor");
  }
}
