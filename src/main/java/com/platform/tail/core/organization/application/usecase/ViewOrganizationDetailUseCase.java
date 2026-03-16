package com.platform.tail.core.organization.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.organization.application.exception.OrganizationNotFoundException;
import com.platform.tail.core.organization.application.query.ViewOrganizationDetailQuery;
import com.platform.tail.core.organization.application.result.ViewOrganizationDetailResult;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;
import java.util.Set;

public final class ViewOrganizationDetailUseCase
    extends AuthorizedUseCase<ViewOrganizationDetailQuery, ViewOrganizationDetailResult> {

  private final OrganizationRepository organizationRepository;
  private final RolePermissionProvider rolePermissionProvider;

  public ViewOrganizationDetailUseCase(
      OrganizationRepository organizationRepository,
      RolePermissionProvider rolePermissionProvider
  ) {
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.rolePermissionProvider = Objects.requireNonNull(rolePermissionProvider, "rolePermissionProvider");
  }

  @Override
  protected void authorize(ViewOrganizationDetailQuery query) {
    AuthenticatedUser actor = query.actor();
    OrganizationId targetOrgId = query.organizationId();

    boolean hasPermissionAndScope = actor.memberships().stream()
        .anyMatch(m -> {
          Set<Permission> permissions = rolePermissionProvider.getPermissions(m.role(), m.organizationType());
          if (!permissions.contains(Permission.ORGANIZATION_VIEW)) {
            return false;
          }
          return organizationRepository.isEqualOrDescendant(m.organizationId(), targetOrgId);
        });

    if (!hasPermissionAndScope) {
      throw new AccessDeniedException("Requires permission organization.view on own or descendant organization");
    }
  }

  @Override
  protected ViewOrganizationDetailResult doExecute(ViewOrganizationDetailQuery query) {
    Organization organization = organizationRepository
        .findById(query.organizationId())
        .orElseThrow(() -> new OrganizationNotFoundException(query.organizationId()));

    return new ViewOrganizationDetailResult(organization);
  }
}
