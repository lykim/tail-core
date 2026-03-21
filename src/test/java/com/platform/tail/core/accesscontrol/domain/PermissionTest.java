package com.platform.tail.core.accesscontrol.domain;

import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.user.domain.ActorMembership;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

final class PermissionTest {

  @Test
  void shouldReturnDotNotationValue() {
    assertEquals("organization.view", Permission.ORGANIZATION_VIEW.value());
    assertEquals("organization.create", Permission.ORGANIZATION_CREATE.value());
    assertEquals("player.activate", Permission.PLAYER_ACTIVATE.value());
    assertEquals("membership.assign_admin", Permission.MEMBERSHIP_ASSIGN_ADMIN.value());
  }

  @Test
  void shouldLookupByValue() {
    assertEquals(Permission.ORGANIZATION_VIEW, Permission.fromValue("organization.view"));
    assertEquals(Permission.PLAYER_CREATE, Permission.fromValue("player.create"));
  }

  @Test
  void shouldCheckAllPermissions() {
    PermissionChecker checker = new PermissionChecker(new LimitedPermissionsProvider());
    ActorMembership membership = new ActorMembership(
        OrganizationId.of(UUID.randomUUID()), OrganizationType.PLATFORM, MembershipRole.OPERATOR
    );

    // Operator has VIEW permissions only
    assertTrue(checker.hasAllPermissions(membership, 
        Permission.ORGANIZATION_VIEW, Permission.USER_VIEW));
    assertFalse(checker.hasAllPermissions(membership, 
        Permission.ORGANIZATION_VIEW, Permission.ORGANIZATION_CREATE));
  }

  @Test
  void shouldCheckAnyPermissions() {
    PermissionChecker checker = new PermissionChecker(new LimitedPermissionsProvider());
    ActorMembership membership = new ActorMembership(
        OrganizationId.of(UUID.randomUUID()), OrganizationType.PLATFORM, MembershipRole.OPERATOR
    );

    // Operator has VIEW permissions only
    assertTrue(checker.hasAnyPermissions(membership, 
        Permission.ORGANIZATION_CREATE, Permission.ORGANIZATION_VIEW));
    assertFalse(checker.hasAnyPermissions(membership, 
        Permission.ORGANIZATION_CREATE, Permission.USER_CREATE));
  }

  private static final class LimitedPermissionsProvider implements RolePermissionProvider {
    @Override
    public Set<Permission> getPermissions(MembershipRole role, OrganizationType organizationType) {
      if (role == MembershipRole.OPERATOR) {
        return Set.of(Permission.ORGANIZATION_VIEW, Permission.USER_VIEW, Permission.PLAYER_VIEW);
      }
      return Set.of();
    }
  }
}
