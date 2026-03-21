package com.platform.tail.core.accesscontrol.domain;

import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.user.domain.ActorMembership;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;
import java.util.Set;

public final class PermissionChecker {

  private final RolePermissionProvider rolePermissionProvider;

  public PermissionChecker(RolePermissionProvider rolePermissionProvider) {
    this.rolePermissionProvider = Objects.requireNonNull(rolePermissionProvider, "rolePermissionProvider");
  }

  public boolean hasPermission(ActorMembership membership, Permission permission) {
    Set<Permission> permissions = rolePermissionProvider.getPermissions(membership.role(), membership.organizationType());
    return permissions.contains(permission);
  }

  public boolean hasPermissionOnPlatform(AuthenticatedUser actor, Permission permission) {
    return actor.memberships().stream()
        .filter(m -> m.organizationType() == OrganizationType.PLATFORM)
        .anyMatch(m -> hasPermission(m, permission));
  }

  public boolean hasAnyPermission(AuthenticatedUser actor, Permission permission) {
    return actor.memberships().stream()
        .anyMatch(m -> hasPermission(m, permission));
  }

  public void requirePermissionOnPlatform(AuthenticatedUser actor, Permission permission) {
    if (!hasPermissionOnPlatform(actor, permission)) {
      throw new AccessDeniedException("Requires permission " + permission.value() + " on platform");
    }
  }

  // ─────────────────────────────────────────────────────────────────────────────
  // Multi-permission support
  // ─────────────────────────────────────────────────────────────────────────────

  public boolean hasAllPermissions(ActorMembership membership, Permission... permissions) {
    Set<Permission> granted = rolePermissionProvider.getPermissions(membership.role(), membership.organizationType());
    for (Permission p : permissions) {
      if (!granted.contains(p)) {
        return false;
      }
    }
    return true;
  }

  public boolean hasAnyPermissions(ActorMembership membership, Permission... permissions) {
    Set<Permission> granted = rolePermissionProvider.getPermissions(membership.role(), membership.organizationType());
    for (Permission p : permissions) {
      if (granted.contains(p)) {
        return true;
      }
    }
    return false;
  }

  public boolean hasAllPermissionsOnPlatform(AuthenticatedUser actor, Permission... permissions) {
    return actor.memberships().stream()
        .filter(m -> m.organizationType() == OrganizationType.PLATFORM)
        .anyMatch(m -> hasAllPermissions(m, permissions));
  }

  public boolean hasAnyPermissionsOnPlatform(AuthenticatedUser actor, Permission... permissions) {
    return actor.memberships().stream()
        .filter(m -> m.organizationType() == OrganizationType.PLATFORM)
        .anyMatch(m -> hasAnyPermissions(m, permissions));
  }

  public void requireAllPermissionsOnPlatform(AuthenticatedUser actor, Permission... permissions) {
    if (!hasAllPermissionsOnPlatform(actor, permissions)) {
      String required = String.join(", ", 
          java.util.stream.Stream.of(permissions).map(Permission::value).toList());
      throw new AccessDeniedException("Requires all permissions: " + required + " on platform");
    }
  }

  public void requireAnyPermissionsOnPlatform(AuthenticatedUser actor, Permission... permissions) {
    if (!hasAnyPermissionsOnPlatform(actor, permissions)) {
      String required = String.join(", ", 
          java.util.stream.Stream.of(permissions).map(Permission::value).toList());
      throw new AccessDeniedException("Requires any of permissions: " + required + " on platform");
    }
  }
}
