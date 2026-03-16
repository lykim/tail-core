package com.platform.tail.core.organization.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.organization.application.command.CreateMerchantOrganizationCommand;
import com.platform.tail.core.organization.application.exception.OrganizationCodeAlreadyExistsException;
import com.platform.tail.core.organization.application.result.CreateMerchantOrganizationResult;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationStatus;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.organization.outport.PlatformProvider;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.shared.outport.UuidGenerator;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;

import java.util.Objects;
import java.util.Set;

public final class CreateMerchantOrganizationUseCase
    extends AuthorizedUseCase<CreateMerchantOrganizationCommand, CreateMerchantOrganizationResult> {

  private final OrganizationRepository organizationRepository;
  private final UuidGenerator uuidGenerator;
  private final PlatformProvider platformProvider;
  private final RolePermissionProvider rolePermissionProvider;

  public CreateMerchantOrganizationUseCase(
      OrganizationRepository organizationRepository,
      UuidGenerator uuidGenerator,
      PlatformProvider platformProvider,
      RolePermissionProvider rolePermissionProvider
  ) {
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.uuidGenerator = Objects.requireNonNull(uuidGenerator, "uuidGenerator");
    this.platformProvider = Objects.requireNonNull(platformProvider, "platformProvider");
    this.rolePermissionProvider = Objects.requireNonNull(rolePermissionProvider, "rolePermissionProvider");
  }

  @Override
  protected void authorize(CreateMerchantOrganizationCommand command) {
    boolean authorized = command.actor().memberships().stream()
        .filter(m -> m.organizationType() == OrganizationType.PLATFORM)
        .anyMatch(m -> {
          Set<Permission> permissions = rolePermissionProvider.getPermissions(m.role(), m.organizationType());
          return permissions.contains(Permission.ORGANIZATION_CREATE);
        });

    if (!authorized) {
      throw new AccessDeniedException("Requires permission organization.create on platform");
    }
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

    return new CreateMerchantOrganizationResult(merchantId);
  }
}
