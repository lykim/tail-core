package com.platform.tail.core.organization.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.organization.application.command.ChangeOrganizationStatusCommand;
import com.platform.tail.core.organization.application.exception.OrganizationNotFoundException;
import com.platform.tail.core.organization.application.result.ChangeOrganizationStatusResult;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationStatus;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;

import java.util.Objects;
import java.util.Set;

public final class ChangeOrganizationStatusUseCase
    extends AuthorizedUseCase<ChangeOrganizationStatusCommand, ChangeOrganizationStatusResult> {

  private final OrganizationRepository organizationRepository;
  private final RolePermissionProvider rolePermissionProvider;

  public ChangeOrganizationStatusUseCase(
      OrganizationRepository organizationRepository,
      RolePermissionProvider rolePermissionProvider
  ) {
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.rolePermissionProvider = Objects.requireNonNull(rolePermissionProvider, "rolePermissionProvider");
  }

  @Override
  protected void authorize(ChangeOrganizationStatusCommand command) {
    Permission requiredPermission = command.targetStatus() == OrganizationStatus.ACTIVE
        ? Permission.ORGANIZATION_ACTIVATE
        : Permission.ORGANIZATION_DEACTIVATE;

    boolean authorized = command.actor().memberships().stream()
        .filter(m -> m.organizationType() == OrganizationType.PLATFORM)
        .anyMatch(m -> {
          Set<Permission> permissions = rolePermissionProvider.getPermissions(m.role(), m.organizationType());
          return permissions.contains(requiredPermission);
        });

    if (!authorized) {
      throw new AccessDeniedException("Requires permission " + requiredPermission.name().toLowerCase() + " on platform");
    }
  }

  @Override
  protected ChangeOrganizationStatusResult doExecute(ChangeOrganizationStatusCommand command) {
    Organization org = organizationRepository.findById(command.organizationId())
        .orElseThrow(() -> new OrganizationNotFoundException(command.organizationId()));

    if (org.type() == OrganizationType.PLATFORM) {
      throw new IllegalArgumentException("Cannot change status of platform organization");
    }

    if (org.status() == command.targetStatus()) {
      return new ChangeOrganizationStatusResult(org.id(), org.status());
    }

    Organization updated = new Organization(
        org.id(),
        org.type(),
        org.parentId(),
        org.name(),
        org.code(),
        command.targetStatus()
    );

    organizationRepository.save(updated);

    return new ChangeOrganizationStatusResult(updated.id(), updated.status());
  }
}
