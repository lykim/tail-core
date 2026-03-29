package com.platform.tail.core.membership.application.command;

import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.membership.domain.MembershipStatus;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.user.domain.AuthenticatedUser;
import com.platform.tail.core.user.domain.UserId;

import java.util.List;
import java.util.Objects;

public record ReplaceUserMembershipsCommand(
    UserId targetUserId,
    List<MembershipEntry> memberships,
    AuthenticatedUser actor
) {
  public ReplaceUserMembershipsCommand {
    Objects.requireNonNull(targetUserId, "targetUserId");
    Objects.requireNonNull(memberships, "memberships");
    Objects.requireNonNull(actor, "actor");
  }

  public record MembershipEntry(
      OrganizationId organizationId,
      MembershipRole role,
      MembershipStatus status
  ) {
    public MembershipEntry {
      Objects.requireNonNull(organizationId, "organizationId");
      Objects.requireNonNull(role, "role");
      Objects.requireNonNull(status, "status");
    }
  }
}
