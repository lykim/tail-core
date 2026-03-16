package com.platform.tail.core.organization.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.organization.application.query.ViewOrganizationsQuery;
import com.platform.tail.core.organization.application.result.ViewOrganizationsResult;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.domain.ActorMembership;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class ViewOrganizationsUseCase
    extends AuthorizedUseCase<ViewOrganizationsQuery, ViewOrganizationsResult> {

  private final OrganizationRepository organizationRepository;
  private final RolePermissionProvider rolePermissionProvider;

  public ViewOrganizationsUseCase(
      OrganizationRepository organizationRepository,
      RolePermissionProvider rolePermissionProvider
  ) {
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.rolePermissionProvider = Objects.requireNonNull(rolePermissionProvider, "rolePermissionProvider");
  }

  @Override
  protected void authorize(ViewOrganizationsQuery query) {
    boolean hasPermission = query.actor().memberships().stream()
        .anyMatch(m -> {
          Set<Permission> permissions = rolePermissionProvider.getPermissions(m.role(), m.organizationType());
          return permissions.contains(Permission.ORGANIZATION_VIEW);
        });

    if (!hasPermission) {
      throw new AccessDeniedException("Requires permission organization.view");
    }
  }

  @Override
  protected ViewOrganizationsResult doExecute(ViewOrganizationsQuery query) {
    Set<Organization> visibleOrganizations = new HashSet<>();

    for (ActorMembership membership : query.actor().memberships()) {
      Set<Permission> permissions = rolePermissionProvider.getPermissions(
          membership.role(), membership.organizationType()
      );

      if (!permissions.contains(Permission.ORGANIZATION_VIEW)) {
        continue;
      }

      if (membership.organizationType() == OrganizationType.PLATFORM) {
        return new ViewOrganizationsResult(organizationRepository.findAll());
      }

      List<Organization> scopedOrgs = organizationRepository.findByIdIncludingDescendants(
          membership.organizationId()
      );
      visibleOrganizations.addAll(scopedOrgs);
    }

    return new ViewOrganizationsResult(new ArrayList<>(visibleOrganizations));
  }
}
