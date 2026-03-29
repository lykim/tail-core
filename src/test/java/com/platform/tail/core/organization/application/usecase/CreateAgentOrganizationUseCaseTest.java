package com.platform.tail.core.organization.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.organization.application.command.CreateAgentOrganizationCommand;
import com.platform.tail.core.organization.application.exception.InvalidParentOrganizationTypeException;
import com.platform.tail.core.organization.application.exception.OrganizationCodeAlreadyExistsException;
import com.platform.tail.core.organization.application.exception.OrganizationNotFoundException;
import com.platform.tail.core.organization.application.result.CreateAgentOrganizationResult;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationCode;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationName;
import com.platform.tail.core.organization.domain.OrganizationStatus;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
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

final class CreateAgentOrganizationUseCaseTest {

  private static final OrganizationId PLATFORM_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000001"));
  private static final OrganizationId MERCHANT_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000002"));

  private static final Organization PLATFORM = new Organization(
      PLATFORM_ID, OrganizationType.PLATFORM, null,
      OrganizationName.of("Platform"), OrganizationCode.of("PLATFORM"), OrganizationStatus.ACTIVE
  );

  private static final Organization MERCHANT = new Organization(
      MERCHANT_ID, OrganizationType.MERCHANT, PLATFORM_ID,
      OrganizationName.of("Merchant Alpha"), OrganizationCode.of("MCH-ALPHA"), OrganizationStatus.ACTIVE
  );

  private static final AuthenticatedUser PLATFORM_ADMIN = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010")),
      Username.of("admin"),
      List.of(new ActorMembership(PLATFORM_ID, OrganizationType.PLATFORM, MembershipRole.ADMIN))
  );

  private static final AuthenticatedUser MERCHANT_OWNER = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000020")),
      Username.of("merchant.owner"),
      List.of(new ActorMembership(MERCHANT_ID, OrganizationType.MERCHANT, MembershipRole.OWNER))
  );

  private static final AuthenticatedUser MERCHANT_OPERATOR = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000030")),
      Username.of("merchant.operator"),
      List.of(new ActorMembership(MERCHANT_ID, OrganizationType.MERCHANT, MembershipRole.OPERATOR))
  );

  @Test
  void shouldCreateAgentWhenPlatformAdminHasPermission() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(MERCHANT);

    FixedUuidGenerator uuidGenerator = new FixedUuidGenerator(
        UUID.fromString("00000000-0000-0000-0000-000000000003")
    );

    CreateAgentOrganizationUseCase useCase = new CreateAgentOrganizationUseCase(
        repository, uuidGenerator, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository()
    );

    CreateAgentOrganizationResult result = useCase.execute(new CreateAgentOrganizationCommand(
        OrganizationName.of("Agent One"),
        OrganizationCode.of("AGT-ONE"),
        MERCHANT_ID,
        PLATFORM_ADMIN
    ));

    assertNotNull(result);
    assertEquals(UUID.fromString("00000000-0000-0000-0000-000000000003"), result.organizationId().value());

    Organization saved = repository.findById(result.organizationId()).orElseThrow();
    assertEquals(OrganizationType.AGENT, saved.type());
    assertEquals(MERCHANT_ID, saved.parentId());
    assertEquals("Agent One", saved.name().value());
    assertEquals("AGT-ONE", saved.code().value());
  }

  @Test
  void shouldCreateAgentWhenMerchantOwnerHasPermission() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(MERCHANT);

    FixedUuidGenerator uuidGenerator = new FixedUuidGenerator(
        UUID.fromString("00000000-0000-0000-0000-000000000003")
    );

    CreateAgentOrganizationUseCase useCase = new CreateAgentOrganizationUseCase(
        repository, uuidGenerator, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository()
    );

    CreateAgentOrganizationResult result = useCase.execute(new CreateAgentOrganizationCommand(
        OrganizationName.of("Agent Two"),
        OrganizationCode.of("AGT-TWO"),
        MERCHANT_ID,
        MERCHANT_OWNER
    ));

    assertNotNull(result);
    Organization saved = repository.findById(result.organizationId()).orElseThrow();
    assertEquals(OrganizationType.AGENT, saved.type());
    assertEquals(MERCHANT_ID, saved.parentId());
  }

  @Test
  void shouldRejectWhenParentIsNotMerchant() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);

    CreateAgentOrganizationUseCase useCase = new CreateAgentOrganizationUseCase(
        repository,
        new FixedUuidGenerator(UUID.fromString("00000000-0000-0000-0000-000000000003")),
        new PermissionChecker(new AllPermissionsProvider()),
        new NoOpAuditEventRepository()
    );

    assertThrows(InvalidParentOrganizationTypeException.class, () -> useCase.execute(new CreateAgentOrganizationCommand(
        OrganizationName.of("Agent One"),
        OrganizationCode.of("AGT-ONE"),
        PLATFORM_ID,
        PLATFORM_ADMIN
    )));
  }

  @Test
  void shouldRejectWhenParentNotFound() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();

    CreateAgentOrganizationUseCase useCase = new CreateAgentOrganizationUseCase(
        repository,
        new FixedUuidGenerator(UUID.fromString("00000000-0000-0000-0000-000000000003")),
        new PermissionChecker(new AllPermissionsProvider()),
        new NoOpAuditEventRepository()
    );

    assertThrows(OrganizationNotFoundException.class, () -> useCase.execute(new CreateAgentOrganizationCommand(
        OrganizationName.of("Agent One"),
        OrganizationCode.of("AGT-ONE"),
        MERCHANT_ID,
        PLATFORM_ADMIN
    )));
  }

  @Test
  void shouldRejectWhenCodeAlreadyExists() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(MERCHANT);
    repository.save(new Organization(
        OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000099")),
        OrganizationType.AGENT, MERCHANT_ID,
        OrganizationName.of("Existing Agent"), OrganizationCode.of("AGT-ONE"), OrganizationStatus.ACTIVE
    ));

    CreateAgentOrganizationUseCase useCase = new CreateAgentOrganizationUseCase(
        repository,
        new FixedUuidGenerator(UUID.fromString("00000000-0000-0000-0000-000000000003")),
        new PermissionChecker(new AllPermissionsProvider()),
        new NoOpAuditEventRepository()
    );

    assertThrows(OrganizationCodeAlreadyExistsException.class, () -> useCase.execute(new CreateAgentOrganizationCommand(
        OrganizationName.of("Agent One"),
        OrganizationCode.of("AGT-ONE"),
        MERCHANT_ID,
        PLATFORM_ADMIN
    )));
  }

  @Test
  void shouldRejectWhenActorLacksPermission() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(MERCHANT);

    CreateAgentOrganizationUseCase useCase = new CreateAgentOrganizationUseCase(
        repository,
        new FixedUuidGenerator(UUID.fromString("00000000-0000-0000-0000-000000000003")),
        new PermissionChecker(new NoPermissionsProvider()),
        new NoOpAuditEventRepository()
    );

    assertThrows(AccessDeniedException.class, () -> useCase.execute(new CreateAgentOrganizationCommand(
        OrganizationName.of("Agent One"),
        OrganizationCode.of("AGT-ONE"),
        MERCHANT_ID,
        MERCHANT_OPERATOR
    )));
  }

  @Test
  void shouldRejectWhenMerchantOwnerTriesToCreateAgentUnderDifferentMerchant() {
    OrganizationId otherMerchantId = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000005"));
    Organization otherMerchant = new Organization(
        otherMerchantId, OrganizationType.MERCHANT, PLATFORM_ID,
        OrganizationName.of("Other Merchant"), OrganizationCode.of("MCH-OTHER"), OrganizationStatus.ACTIVE
    );

    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(MERCHANT);
    repository.save(otherMerchant);

    CreateAgentOrganizationUseCase useCase = new CreateAgentOrganizationUseCase(
        repository,
        new FixedUuidGenerator(UUID.fromString("00000000-0000-0000-0000-000000000003")),
        new PermissionChecker(new AllPermissionsProvider()),
        new NoOpAuditEventRepository()
    );

    assertThrows(AccessDeniedException.class, () -> useCase.execute(new CreateAgentOrganizationCommand(
        OrganizationName.of("Agent One"),
        OrganizationCode.of("AGT-ONE"),
        otherMerchantId,
        MERCHANT_OWNER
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
