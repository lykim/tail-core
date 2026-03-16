package com.platform.tail.core.accesscontrol.outport;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.organization.domain.OrganizationType;

import java.util.Set;

public interface RolePermissionProvider {
  Set<Permission> getPermissions(MembershipRole role, OrganizationType organizationType);
}
