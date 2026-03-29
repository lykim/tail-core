package com.platform.tail.core.user.application.result;

import com.platform.tail.core.membership.domain.MembershipId;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.user.domain.User;
import com.platform.tail.core.user.domain.UserId;
import com.platform.tail.core.user.domain.UserStatus;
import com.platform.tail.core.user.domain.Username;

import java.util.List;
import java.util.Objects;

public record CreateBackofficeUserResult(
    UserId userId,
    Username username,
    UserStatus status,
    List<CreatedMembership> memberships,
    User user
) {
  public CreateBackofficeUserResult {
    Objects.requireNonNull(userId, "userId");
    Objects.requireNonNull(username, "username");
    Objects.requireNonNull(status, "status");
    Objects.requireNonNull(memberships, "memberships");
    Objects.requireNonNull(user, "user");
  }

  public record CreatedMembership(
      MembershipId membershipId,
      OrganizationId organizationId,
      MembershipRole role
  ) {
    public CreatedMembership {
      Objects.requireNonNull(membershipId, "membershipId");
      Objects.requireNonNull(organizationId, "organizationId");
      Objects.requireNonNull(role, "role");
    }
  }
}
