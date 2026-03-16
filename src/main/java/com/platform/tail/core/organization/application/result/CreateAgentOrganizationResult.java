package com.platform.tail.core.organization.application.result;

import com.platform.tail.core.organization.domain.OrganizationId;

import java.util.Objects;

public record CreateAgentOrganizationResult(OrganizationId organizationId) {
  public CreateAgentOrganizationResult {
    Objects.requireNonNull(organizationId, "organizationId");
  }
}
