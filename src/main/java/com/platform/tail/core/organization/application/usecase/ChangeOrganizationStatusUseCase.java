package com.platform.tail.core.organization.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.organization.application.command.ChangeOrganizationStatusCommand;
import com.platform.tail.core.organization.application.exception.OrganizationNotFoundException;
import com.platform.tail.core.organization.application.result.ChangeOrganizationStatusResult;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationStatus;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.audit.domain.AuditSnapshot;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;

import java.util.Objects;
import java.util.Optional;

public final class ChangeOrganizationStatusUseCase
    extends AuthorizedUseCase<ChangeOrganizationStatusCommand, ChangeOrganizationStatusResult> {

  private final OrganizationRepository organizationRepository;
  private final PermissionChecker permissionChecker;

  public ChangeOrganizationStatusUseCase(
      OrganizationRepository organizationRepository,
      PermissionChecker permissionChecker,
      AuditEventRepository auditEventRepository
  ) {
    super(auditEventRepository);
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
  }

  @Override
  protected void authorize(ChangeOrganizationStatusCommand command) {
    Permission requiredPermission = command.targetStatus() == OrganizationStatus.ACTIVE
        ? Permission.ORGANIZATION_ACTIVATE
        : Permission.ORGANIZATION_DEACTIVATE;

    permissionChecker.requirePermissionOnPlatform(command.actor(), requiredPermission);
  }

  @Override
  protected ChangeOrganizationStatusResult doExecute(ChangeOrganizationStatusCommand command) {
    Organization org = organizationRepository.findById(command.organizationId())
        .orElseThrow(() -> new OrganizationNotFoundException(command.organizationId()));

    if (org.status() == command.targetStatus()) {
      return new ChangeOrganizationStatusResult(org.id(), org.status(), org, org);
    }

    Organization updated = org.withStatus(command.targetStatus());
    organizationRepository.save(updated);

    return new ChangeOrganizationStatusResult(updated.id(), updated.status(), org, updated);
  }

  @Override
  protected Optional<AuditSnapshot> captureAuditSnapshot(
      ChangeOrganizationStatusCommand command,
      ChangeOrganizationStatusResult result
  ) {
    return Optional.of(AuditSnapshot.forUpdate(
        result.organizationId().value().toString(),
        result.before(),
        result.after(),
        toActorInfo(command.actor())
    ));
  }
}
