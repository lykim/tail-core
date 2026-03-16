package com.platform.tail.core.membership.application.command;

import com.platform.tail.core.membership.domain.MembershipId;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record ChangeMembershipRoleCommand(
    MembershipId membershipId,
    MembershipRole targetRole,
    AuthenticatedUser actor
) {
  public ChangeMembershipRoleCommand {
    Objects.requireNonNull(membershipId, "membershipId");
    Objects.requireNonNull(targetRole, "targetRole");
    Objects.requireNonNull(actor, "actor");
  }
}
