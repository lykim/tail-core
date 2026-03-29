package com.platform.tail.core.organization.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.organization.application.command.CreateAgentOrganizationCommand;
import com.platform.tail.core.organization.application.exception.InvalidParentOrganizationTypeException;
import com.platform.tail.core.organization.application.exception.OrganizationCodeAlreadyExistsException;
import com.platform.tail.core.organization.application.exception.OrganizationNotFoundException;
import com.platform.tail.core.organization.application.result.CreateAgentOrganizationResult;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationStatus;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.shared.outport.UuidGenerator;
import com.platform.tail.core.audit.domain.AuditSnapshot;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.domain.ActorMembership;

import java.util.Objects;
import java.util.Optional;

public final class CreateAgentOrganizationUseCase
    extends AuthorizedUseCase<CreateAgentOrganizationCommand, CreateAgentOrganizationResult> {

  private final OrganizationRepository organizationRepository;
  private final UuidGenerator uuidGenerator;
  private final PermissionChecker permissionChecker;

  public CreateAgentOrganizationUseCase(
      OrganizationRepository organizationRepository,
      UuidGenerator uuidGenerator,
      PermissionChecker permissionChecker,
      AuditEventRepository auditEventRepository
  ) {
    super(auditEventRepository);
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.uuidGenerator = Objects.requireNonNull(uuidGenerator, "uuidGenerator");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
  }

  @Override
  protected void authorize(CreateAgentOrganizationCommand command) {
    boolean authorized = command.actor().memberships().stream()
        .anyMatch(m -> hasPermissionInScope(m, command.parentOrganizationId()));

    if (!authorized) {
      throw new AccessDeniedException("Requires permission " + Permission.ORGANIZATION_CREATE.value() + " on platform or parent merchant");
    }
  }

  private boolean hasPermissionInScope(ActorMembership membership, OrganizationId parentOrgId) {
    if (!permissionChecker.hasPermission(membership, Permission.ORGANIZATION_CREATE)) {
      return false;
    }

    if (membership.organizationType() == OrganizationType.PLATFORM) {
      return true;
    }

    if (membership.organizationType() == OrganizationType.MERCHANT) {
      return membership.organizationId().equals(parentOrgId);
    }

    return false;
  }

  @Override
  protected CreateAgentOrganizationResult doExecute(CreateAgentOrganizationCommand command) {
    Organization parentOrg = organizationRepository.findById(command.parentOrganizationId())
        .orElseThrow(() -> new OrganizationNotFoundException(command.parentOrganizationId()));

    if (parentOrg.type() != OrganizationType.MERCHANT) {
      throw new InvalidParentOrganizationTypeException(OrganizationType.MERCHANT, parentOrg.type());
    }

    if (organizationRepository.existsByCode(command.code())) {
      throw new OrganizationCodeAlreadyExistsException(command.code().value());
    }

    OrganizationId agentId = OrganizationId.of(uuidGenerator.generate());

    Organization agent = new Organization(
        agentId,
        OrganizationType.AGENT,
        parentOrg.id(),
        command.name(),
        command.code(),
        OrganizationStatus.ACTIVE
    );

    organizationRepository.save(agent);

    return new CreateAgentOrganizationResult(agentId, agent);
  }

  @Override
  protected Optional<AuditSnapshot> captureAuditSnapshot(
      CreateAgentOrganizationCommand command,
      CreateAgentOrganizationResult result
  ) {
    return Optional.of(AuditSnapshot.forCreate(
        result.organizationId().value().toString(),
        result.organization(),
        toActorInfo(command.actor())
    ));
  }
}
