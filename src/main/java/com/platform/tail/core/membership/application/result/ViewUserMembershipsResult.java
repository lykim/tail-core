package com.platform.tail.core.membership.application.result;

import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.membership.domain.MembershipStatus;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationType;

import java.util.List;
import java.util.Objects;

public record ViewUserMembershipsResult(List<MembershipItem> items) {
  public ViewUserMembershipsResult {
    Objects.requireNonNull(items, "items");
  }

  public record MembershipItem(
      OrganizationId organizationId,
      String organizationName,
      String organizationCode,
      OrganizationType organizationType,
      MembershipRole role,
      MembershipStatus status
  ) {}
}
