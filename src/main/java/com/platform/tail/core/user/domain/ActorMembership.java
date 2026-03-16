package com.platform.tail.core.user.domain;

import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationType;

import java.util.Objects;

public record ActorMembership(
    OrganizationId organizationId,
    OrganizationType organizationType,
    MembershipRole role
) {
  public ActorMembership {
    Objects.requireNonNull(organizationId, "organizationId");
    Objects.requireNonNull(organizationType, "organizationType");
    Objects.requireNonNull(role, "role");
  }
}
