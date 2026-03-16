package com.platform.tail.core.membership.application.command;

import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.membership.domain.MembershipStatus;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.user.domain.AuthenticatedUser;
import com.platform.tail.core.user.domain.UserId;

import java.util.Objects;

public record AssignMembershipCommand(
    UserId targetUserId,
    OrganizationId targetOrganizationId,
    MembershipRole role,
    MembershipStatus status,
    AuthenticatedUser actor
) {
  public AssignMembershipCommand {
    Objects.requireNonNull(targetUserId, "targetUserId");
    Objects.requireNonNull(targetOrganizationId, "targetOrganizationId");
    Objects.requireNonNull(role, "role");
    Objects.requireNonNull(status, "status");
    Objects.requireNonNull(actor, "actor");
  }
}
