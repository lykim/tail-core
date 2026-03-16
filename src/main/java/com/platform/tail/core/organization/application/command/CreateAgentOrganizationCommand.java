package com.platform.tail.core.organization.application.command;

import com.platform.tail.core.organization.domain.OrganizationCode;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationName;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record CreateAgentOrganizationCommand(
    OrganizationName name,
    OrganizationCode code,
    OrganizationId parentOrganizationId,
    AuthenticatedUser actor
) {
  public CreateAgentOrganizationCommand {
    Objects.requireNonNull(name, "name");
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(parentOrganizationId, "parentOrganizationId");
    Objects.requireNonNull(actor, "actor");
  }
}
