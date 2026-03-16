package com.platform.tail.core.membership.domain;

import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.user.domain.UserId;

import java.util.Objects;

public final class Membership {
  private final MembershipId id;
  private final UserId userId;
  private final OrganizationId organizationId;
  private final MembershipRole role;
  private final MembershipStatus status;

  public Membership(MembershipId id, UserId userId, OrganizationId organizationId, MembershipRole role, MembershipStatus status) {
    this.id = Objects.requireNonNull(id, "id");
    this.userId = Objects.requireNonNull(userId, "userId");
    this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
    this.role = Objects.requireNonNull(role, "role");
    this.status = Objects.requireNonNull(status, "status");
  }

  public MembershipId id() {
    return id;
  }

  public UserId userId() {
    return userId;
  }

  public OrganizationId organizationId() {
    return organizationId;
  }

  public MembershipRole role() {
    return role;
  }

  public MembershipStatus status() {
    return status;
  }

  @Override
  public boolean equals(Object o) {
    return o instanceof Membership that && id.equals(that.id);
  }

  @Override
  public int hashCode() {
    return id.hashCode();
  }
}
