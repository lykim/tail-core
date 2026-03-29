package com.platform.tail.core.organization.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.organization.application.query.ViewOrganizationDetailQuery;
import com.platform.tail.core.organization.application.result.ViewOrganizationDetailResult;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationCode;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationName;
import com.platform.tail.core.organization.domain.OrganizationStatus;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.user.domain.ActorMembership;
import com.platform.tail.core.user.domain.AuthenticatedUser;
import com.platform.tail.core.user.domain.UserId;
import com.platform.tail.core.user.domain.Username;
import com.platform.tail.core.shared.test.NoOpAuditEventRepository;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class ViewOrganizationDetailUseCaseTest {

  private static final OrganizationId PLATFORM_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000001"));
  private static final OrganizationId MERCHANT_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000002"));
  private static final OrganizationId AGENT_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000003"));
  private static final OrganizationId OTHER_MERCHANT_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000004"));

  private static final Organization PLATFORM = new Organization(
      PLATFORM_ID, OrganizationType.PLATFORM, null,
      OrganizationName.of("Platform"), OrganizationCode.of("PLATFORM"), OrganizationStatus.ACTIVE
  );
  private static final Organization MERCHANT = new Organization(
      MERCHANT_ID, OrganizationType.MERCHANT, PLATFORM_ID,
      OrganizationName.of("Merchant A"), OrganizationCode.of("MCH-A"), OrganizationStatus.ACTIVE
  );
  private static final Organization AGENT = new Organization(
      AGENT_ID, OrganizationType.AGENT, MERCHANT_ID,
      OrganizationName.of("Agent One"), OrganizationCode.of("AGT-1"), OrganizationStatus.ACTIVE
  );
  private static final Organization OTHER_MERCHANT = new Organization(
      OTHER_MERCHANT_ID, OrganizationType.MERCHANT, PLATFORM_ID,
      OrganizationName.of("Merchant B"), OrganizationCode.of("MCH-B"), OrganizationStatus.ACTIVE
  );

  private static final AuthenticatedUser PLATFORM_ADMIN = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010")),
      Username.of("admin"),
      List.of(new ActorMembership(PLATFORM_ID, OrganizationType.PLATFORM, MembershipRole.ADMIN))
  );

  private static final AuthenticatedUser MERCHANT_OPERATOR = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000020")),
      Username.of("merchant.operator"),
      List.of(new ActorMembership(MERCHANT_ID, OrganizationType.MERCHANT, MembershipRole.OPERATOR))
  );

  @Test
  void shouldReturnOrganizationWhenActorHasPermissionAndScope() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(MERCHANT);

    ViewOrganizationDetailUseCase useCase = new ViewOrganizationDetailUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    ViewOrganizationDetailResult result = useCase.execute(new ViewOrganizationDetailQuery(MERCHANT_ID, PLATFORM_ADMIN));

    assertNotNull(result);
    assertEquals("MCH-A", result.organization().code().value());
  }

  @Test
  void shouldAllowViewingOwnOrganization() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(MERCHANT);

    ViewOrganizationDetailUseCase useCase = new ViewOrganizationDetailUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    ViewOrganizationDetailResult result = useCase.execute(new ViewOrganizationDetailQuery(MERCHANT_ID, MERCHANT_OPERATOR));

    assertNotNull(result);
    assertEquals("MCH-A", result.organization().code().value());
  }

  @Test
  void shouldAllowViewingDescendantOrganization() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(MERCHANT);
    repository.save(AGENT);

    ViewOrganizationDetailUseCase useCase = new ViewOrganizationDetailUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    ViewOrganizationDetailResult result = useCase.execute(new ViewOrganizationDetailQuery(AGENT_ID, MERCHANT_OPERATOR));

    assertNotNull(result);
    assertEquals("AGT-1", result.organization().code().value());
  }

  @Test
  void shouldRejectWhenViewingSiblingOrganization() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(MERCHANT);
    repository.save(OTHER_MERCHANT);

    ViewOrganizationDetailUseCase useCase = new ViewOrganizationDetailUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    assertThrows(AccessDeniedException.class, () ->
        useCase.execute(new ViewOrganizationDetailQuery(OTHER_MERCHANT_ID, MERCHANT_OPERATOR))
    );
  }

  @Test
  void shouldRejectWhenViewingParentOrganization() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(MERCHANT);

    ViewOrganizationDetailUseCase useCase = new ViewOrganizationDetailUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    assertThrows(AccessDeniedException.class, () ->
        useCase.execute(new ViewOrganizationDetailQuery(PLATFORM_ID, MERCHANT_OPERATOR))
    );
  }

  @Test
  void shouldRejectWhenActorLacksPermission() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(MERCHANT);

    ViewOrganizationDetailUseCase useCase = new ViewOrganizationDetailUseCase(repository, new PermissionChecker(new NoPermissionsProvider()), new NoOpAuditEventRepository());

    assertThrows(AccessDeniedException.class, () ->
        useCase.execute(new ViewOrganizationDetailQuery(MERCHANT_ID, MERCHANT_OPERATOR))
    );
  }

  @Test
  void shouldThrowAccessDeniedWhenOrganizationNotFoundAndOutOfScope() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(MERCHANT);

    ViewOrganizationDetailUseCase useCase = new ViewOrganizationDetailUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    assertThrows(AccessDeniedException.class, () ->
        useCase.execute(new ViewOrganizationDetailQuery(OTHER_MERCHANT_ID, MERCHANT_OPERATOR))
    );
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
      return List.of();
    }

    @Override
    public List<Organization> findByIdIncludingDescendants(OrganizationId id) {
      return List.of();
    }

    @Override
    public boolean isEqualOrDescendant(OrganizationId ancestorId, OrganizationId targetId) {
      if (ancestorId.equals(targetId)) {
        return true;
      }
      Organization current = storage.get(targetId.value());
      while (current != null && current.parentId() != null) {
        if (current.parentId().equals(ancestorId)) {
          return true;
        }
        current = storage.get(current.parentId().value());
      }
      return false;
    }

    @Override
    public Organization save(Organization organization) {
      storage.put(organization.id().value(), organization);
      return organization;
    }
  }
}
