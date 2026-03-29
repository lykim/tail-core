package com.platform.tail.core.organization.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.organization.application.command.CreateMerchantOrganizationCommand;
import com.platform.tail.core.organization.application.exception.OrganizationCodeAlreadyExistsException;
import com.platform.tail.core.organization.application.exception.PlatformNotFoundException;
import com.platform.tail.core.organization.application.result.CreateMerchantOrganizationResult;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationCode;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationName;
import com.platform.tail.core.organization.domain.OrganizationStatus;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.organization.outport.PlatformProvider;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.shared.outport.UuidGenerator;
import com.platform.tail.core.user.domain.ActorMembership;
import com.platform.tail.core.user.domain.AuthenticatedUser;
import com.platform.tail.core.user.domain.UserId;
import com.platform.tail.core.user.domain.Username;
import com.platform.tail.core.shared.test.NoOpAuditEventRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class CreateMerchantOrganizationUseCaseTest {

  private static final OrganizationId PLATFORM_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000001"));
  private static final Organization PLATFORM = new Organization(
      PLATFORM_ID, OrganizationType.PLATFORM, null,
      OrganizationName.of("Platform"), OrganizationCode.of("PLATFORM"), OrganizationStatus.ACTIVE
  );

  private static final AuthenticatedUser ADMIN_ACTOR = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010")),
      Username.of("admin"),
      List.of(new ActorMembership(PLATFORM_ID, OrganizationType.PLATFORM, MembershipRole.ADMIN))
  );

  private static final AuthenticatedUser OPERATOR_ACTOR = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000020")),
      Username.of("operator"),
      List.of(new ActorMembership(PLATFORM_ID, OrganizationType.PLATFORM, MembershipRole.OPERATOR))
  );

  @Test
  void shouldCreateMerchantWhenCodeIsUnique() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);

    FixedUuidGenerator uuidGenerator = new FixedUuidGenerator(
        UUID.fromString("00000000-0000-0000-0000-000000000002")
    );

    CreateMerchantOrganizationUseCase useCase = new CreateMerchantOrganizationUseCase(
        repository, uuidGenerator, new StubPlatformProvider(PLATFORM), new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository()
    );

    CreateMerchantOrganizationResult result = useCase.execute(new CreateMerchantOrganizationCommand(
        OrganizationName.of("Merchant A"),
        OrganizationCode.of("M-A"),
        ADMIN_ACTOR
    ));

    assertNotNull(result);
    assertEquals(UUID.fromString("00000000-0000-0000-0000-000000000002"), result.organizationId().value());

    Organization saved = repository.findById(result.organizationId()).orElseThrow();
    assertEquals(OrganizationType.MERCHANT, saved.type());
    assertEquals(PLATFORM_ID, saved.parentId());
    assertEquals("Merchant A", saved.name().value());
    assertEquals("M-A", saved.code().value());
  }

  @Test
  void shouldRejectWhenCodeAlreadyExists() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(new Organization(
        OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000099")),
        OrganizationType.MERCHANT, PLATFORM_ID,
        OrganizationName.of("Existing"), OrganizationCode.of("M-A"), OrganizationStatus.ACTIVE
    ));

    CreateMerchantOrganizationUseCase useCase = new CreateMerchantOrganizationUseCase(
        repository,
        new FixedUuidGenerator(UUID.fromString("00000000-0000-0000-0000-000000000002")),
        new StubPlatformProvider(PLATFORM),
        new PermissionChecker(new AllPermissionsProvider()),
        new NoOpAuditEventRepository()
    );

    assertThrows(OrganizationCodeAlreadyExistsException.class, () -> useCase.execute(new CreateMerchantOrganizationCommand(
        OrganizationName.of("Merchant A"),
        OrganizationCode.of("M-A"),
        ADMIN_ACTOR
    )));
  }

  @Test
  void shouldRejectWhenPlatformNotFound() {
    CreateMerchantOrganizationUseCase useCase = new CreateMerchantOrganizationUseCase(
        new InMemoryOrganizationRepository(),
        new FixedUuidGenerator(UUID.fromString("00000000-0000-0000-0000-000000000002")),
        new MissingPlatformProvider(),
        new PermissionChecker(new AllPermissionsProvider()),
        new NoOpAuditEventRepository()
    );

    assertThrows(PlatformNotFoundException.class, () -> useCase.execute(new CreateMerchantOrganizationCommand(
        OrganizationName.of("Merchant A"),
        OrganizationCode.of("M-A"),
        ADMIN_ACTOR
    )));
  }

  @Test
  void shouldRejectWhenActorLacksPermission() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);

    CreateMerchantOrganizationUseCase useCase = new CreateMerchantOrganizationUseCase(
        repository,
        new FixedUuidGenerator(UUID.fromString("00000000-0000-0000-0000-000000000002")),
        new StubPlatformProvider(PLATFORM),
        new PermissionChecker(new NoPermissionsProvider()),
        new NoOpAuditEventRepository()
    );

    assertThrows(AccessDeniedException.class, () -> useCase.execute(new CreateMerchantOrganizationCommand(
        OrganizationName.of("Merchant A"),
        OrganizationCode.of("M-A"),
        OPERATOR_ACTOR
    )));
  }

  private static final class FixedUuidGenerator implements UuidGenerator {
    private final UUID next;

    private FixedUuidGenerator(UUID next) {
      this.next = next;
    }

    @Override
    public UUID generate() {
      return next;
    }
  }

  private static final class StubPlatformProvider implements PlatformProvider {
    private final Organization platform;

    private StubPlatformProvider(Organization platform) {
      this.platform = platform;
    }

    @Override
    public Organization getPlatform() {
      return platform;
    }
  }

  private static final class MissingPlatformProvider implements PlatformProvider {
    @Override
    public Organization getPlatform() {
      throw new PlatformNotFoundException();
    }
  }

  private static final class AllPermissionsProvider implements RolePermissionProvider {
    @Override
    public Set<Permission> getPermissions(MembershipRole role, OrganizationType organizationType) {
      return Set.of(Permission.values());
    }
  }

  private static final class NoPermissionsProvider implements RolePermissionProvider {
    @Override
    public Set<Permission> getPermissions(MembershipRole role, OrganizationType organizationType) {
      return Set.of();
    }
  }

  private static final class InMemoryOrganizationRepository implements OrganizationRepository {
    private final Map<UUID, Organization> storage = new HashMap<>();

    @Override
    public Optional<Organization> findById(OrganizationId id) {
      return Optional.ofNullable(storage.get(id.value()));
    }

    @Override
    public Optional<Organization> findPlatform() {
      return storage.values().stream()
          .filter(o -> o.type() == OrganizationType.PLATFORM)
          .findFirst();
    }

    @Override
    public boolean existsByCode(OrganizationCode code) {
      return storage.values().stream().anyMatch(o -> o.code().equals(code));
    }

    @Override
    public List<Organization> findAll() {
      return new ArrayList<>(storage.values());
    }

    @Override
    public List<Organization> findByIdIncludingDescendants(OrganizationId id) {
      return List.of();
    }

    @Override
    public boolean isEqualOrDescendant(OrganizationId ancestorId, OrganizationId targetId) {
      return ancestorId.equals(targetId);
    }

    @Override
    public Organization save(Organization organization) {
      storage.put(organization.id().value(), organization);
      return organization;
    }
  }
}
