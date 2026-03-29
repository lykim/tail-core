package com.platform.tail.core.membership.application.result;

import com.platform.tail.core.membership.domain.Membership;

import java.util.List;
import java.util.Objects;

public record ReplaceUserMembershipsResult(
    int totalAssigned,
    List<String> assignedOrganizationIds,
    List<Membership> before,
    List<Membership> after
) {
  public ReplaceUserMembershipsResult {
    Objects.requireNonNull(assignedOrganizationIds, "assignedOrganizationIds");
    Objects.requireNonNull(before, "before");
    Objects.requireNonNull(after, "after");
  }
}
