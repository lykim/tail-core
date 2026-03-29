package com.platform.tail.core.membership.application.result;

import com.platform.tail.core.membership.domain.Membership;
import com.platform.tail.core.membership.domain.MembershipId;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.user.domain.UserId;

import java.util.Objects;

public record ChangeMembershipRoleResult(
    MembershipId membershipId,
    UserId userId,
    OrganizationId organizationId,
    MembershipRole role,
    Membership before,
    Membership after
) {
  public ChangeMembershipRoleResult {
    Objects.requireNonNull(membershipId, "membershipId");
    Objects.requireNonNull(userId, "userId");
    Objects.requireNonNull(organizationId, "organizationId");
    Objects.requireNonNull(role, "role");
    Objects.requireNonNull(before, "before");
    Objects.requireNonNull(after, "after");
  }
}
