package com.platform.tail.core.user.application.command;

import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.user.domain.AuthenticatedUser;
import com.platform.tail.core.user.domain.UserStatus;
import com.platform.tail.core.user.domain.Username;

import java.util.List;
import java.util.Objects;

public record CreateBackofficeUserCommand(
    Username username,
    String plainPassword,
    UserStatus status,
    List<MembershipAssignment> memberships,
    AuthenticatedUser actor
) {
  public CreateBackofficeUserCommand {
    Objects.requireNonNull(username, "username");
    Objects.requireNonNull(plainPassword, "plainPassword");
    Objects.requireNonNull(status, "status");
    Objects.requireNonNull(memberships, "memberships");
    Objects.requireNonNull(actor, "actor");
    if (memberships.isEmpty()) {
      throw new IllegalArgumentException("At least one membership is required");
    }
  }

  public record MembershipAssignment(
      OrganizationId organizationId,
      MembershipRole role
  ) {
    public MembershipAssignment {
      Objects.requireNonNull(organizationId, "organizationId");
      Objects.requireNonNull(role, "role");
    }
  }
}
