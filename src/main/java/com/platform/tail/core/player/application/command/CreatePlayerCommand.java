package com.platform.tail.core.player.application.command;

import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record CreatePlayerCommand(
    String username,
    String code,
    String displayName,
    OrganizationId registeredOrganizationId,
    OrganizationId parentAgentOrganizationId,
    AuthenticatedUser actor
) {
  public CreatePlayerCommand {
    Objects.requireNonNull(displayName, "displayName");
    Objects.requireNonNull(registeredOrganizationId, "registeredOrganizationId");
    Objects.requireNonNull(actor, "actor");
    if ((username == null || username.isBlank()) && (code == null || code.isBlank())) {
      throw new IllegalArgumentException("Either username or code must be provided");
    }
  }
}
