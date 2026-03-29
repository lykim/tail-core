package com.platform.tail.core.organization.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.organization.application.command.CreateMerchantOrganizationCommand;
import com.platform.tail.core.organization.application.exception.OrganizationCodeAlreadyExistsException;
import com.platform.tail.core.organization.application.result.CreateMerchantOrganizationResult;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationStatus;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.organization.outport.PlatformProvider;
import com.platform.tail.core.shared.outport.UuidGenerator;
import com.platform.tail.core.audit.domain.AuditSnapshot;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;

import java.util.Objects;
import java.util.Optional;

public final class CreateMerchantOrganizationUseCase
    extends AuthorizedUseCase<CreateMerchantOrganizationCommand, CreateMerchantOrganizationResult> {

  private final OrganizationRepository organizationRepository;
  private final UuidGenerator uuidGenerator;
  private final PlatformProvider platformProvider;
  private final PermissionChecker permissionChecker;

  public CreateMerchantOrganizationUseCase(
      OrganizationRepository organizationRepository,
      UuidGenerator uuidGenerator,
      PlatformProvider platformProvider,
      PermissionChecker permissionChecker,
      AuditEventRepository auditEventRepository
  ) {
    super(auditEventRepository);
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.uuidGenerator = Objects.requireNonNull(uuidGenerator, "uuidGenerator");
    this.platformProvider = Objects.requireNonNull(platformProvider, "platformProvider");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
  }

  @Override
  protected void authorize(CreateMerchantOrganizationCommand command) {
    permissionChecker.requirePermissionOnPlatform(command.actor(), Permission.ORGANIZATION_CREATE);
  }

  @Override
  protected CreateMerchantOrganizationResult doExecute(CreateMerchantOrganizationCommand command) {
    if (organizationRepository.existsByCode(command.code())) {
      throw new OrganizationCodeAlreadyExistsException(command.code().value());
    }

    Organization platform = platformProvider.getPlatform();

    OrganizationId merchantId = OrganizationId.of(uuidGenerator.generate());

    Organization merchant = new Organization(
        merchantId,
        OrganizationType.MERCHANT,
        platform.id(),
        command.name(),
        command.code(),
        OrganizationStatus.ACTIVE
    );

    organizationRepository.save(merchant);

    return new CreateMerchantOrganizationResult(merchantId, merchant);
  }

  @Override
  protected Optional<AuditSnapshot> captureAuditSnapshot(
      CreateMerchantOrganizationCommand command,
      CreateMerchantOrganizationResult result
  ) {
    return Optional.of(AuditSnapshot.forCreate(
        result.organizationId().value().toString(),
        result.organization(),
        toActorInfo(command.actor())
    ));
  }
}
