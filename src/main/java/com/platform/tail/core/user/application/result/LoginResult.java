package com.platform.tail.core.user.application.result;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationType;

import java.util.List;
import java.util.Objects;
import java.util.Set;

public record LoginResult(String accessToken, List<MembershipPermissions> memberships) {
  public LoginResult {
    Objects.requireNonNull(accessToken, "accessToken");
    memberships = memberships == null ? List.of() : List.copyOf(memberships);
  }

  public record MembershipPermissions(
      OrganizationId organizationId,
      OrganizationType organizationType,
      MembershipRole role,
      Set<Permission> permissions
  ) {
    public MembershipPermissions {
      Objects.requireNonNull(organizationId, "organizationId");
      Objects.requireNonNull(organizationType, "organizationType");
      Objects.requireNonNull(role, "role");
      permissions = permissions == null ? Set.of() : Set.copyOf(permissions);
    }
  }
}
