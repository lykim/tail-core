package com.platform.tail.core.membership.application.result;

import com.platform.tail.core.membership.domain.Membership;
import com.platform.tail.core.membership.domain.MembershipId;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.membership.domain.MembershipStatus;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.user.domain.UserId;

import java.util.Objects;

public record AssignMembershipResult(
    MembershipId membershipId,
    UserId userId,
    OrganizationId organizationId,
    MembershipRole role,
    MembershipStatus status,
    Membership membership
) {
  public AssignMembershipResult {
    Objects.requireNonNull(membershipId, "membershipId");
    Objects.requireNonNull(userId, "userId");
    Objects.requireNonNull(organizationId, "organizationId");
    Objects.requireNonNull(role, "role");
    Objects.requireNonNull(status, "status");
    Objects.requireNonNull(membership, "membership");
  }
}
