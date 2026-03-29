package com.platform.tail.core.organization.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.organization.application.query.ViewOrganizationsQuery;
import com.platform.tail.core.organization.application.result.ViewOrganizationsResult;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ViewOrganizationsUseCaseTest {

  private static final OrganizationId PLATFORM_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000001"));
  private static final OrganizationId MERCHANT_A_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000002"));
  private static final OrganizationId MERCHANT_B_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000003"));
  private static final OrganizationId AGENT_A1_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000004"));

  private static final Organization PLATFORM = new Organization(
      PLATFORM_ID, OrganizationType.PLATFORM, null,
      OrganizationName.of("Platform"), OrganizationCode.of("PLATFORM"), OrganizationStatus.ACTIVE
  );
  private static final Organization MERCHANT_A = new Organization(
      MERCHANT_A_ID, OrganizationType.MERCHANT, PLATFORM_ID,
      OrganizationName.of("Merchant A"), OrganizationCode.of("MCH-A"), OrganizationStatus.ACTIVE
  );
  private static final Organization MERCHANT_B = new Organization(
      MERCHANT_B_ID, OrganizationType.MERCHANT, PLATFORM_ID,
      OrganizationName.of("Merchant B"), OrganizationCode.of("MCH-B"), OrganizationStatus.ACTIVE
  );
  private static final Organization AGENT_A1 = new Organization(
      AGENT_A1_ID, OrganizationType.AGENT, MERCHANT_A_ID,
      OrganizationName.of("Agent A1"), OrganizationCode.of("AGT-A1"), OrganizationStatus.ACTIVE
  );

  private static final AuthenticatedUser PLATFORM_ADMIN = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010")),
      Username.of("admin"),
      List.of(new ActorMembership(PLATFORM_ID, OrganizationType.PLATFORM, MembershipRole.ADMIN))
  );

  private static final AuthenticatedUser MERCHANT_A_OPERATOR = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000020")),
      Username.of("merchant.a.operator"),
      List.of(new ActorMembership(MERCHANT_A_ID, OrganizationType.MERCHANT, MembershipRole.OPERATOR))
  );

  private static final AuthenticatedUser NO_PERMISSION_USER = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000030")),
      Username.of("no.permission"),
      List.of(new ActorMembership(MERCHANT_A_ID, OrganizationType.MERCHANT, MembershipRole.OPERATOR))
  );

  private static final AuthenticatedUser AGENT_ONLY_USER = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000040")),
      Username.of("agent.only"),
      List.of(new ActorMembership(AGENT_A1_ID, OrganizationType.AGENT, MembershipRole.OPERATOR))
  );

  @Test
  void shouldReturnAllOrganizationsForPlatformAdmin() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(MERCHANT_A);
    repository.save(MERCHANT_B);
    repository.save(AGENT_A1);

    ViewOrganizationsUseCase useCase = new ViewOrganizationsUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    ViewOrganizationsResult result = useCase.execute(ViewOrganizationsQuery.of(PLATFORM_ADMIN));

    assertEquals(4, result.page().items().size());
  }

  @Test
  void shouldReturnScopedOrganizationsForMerchantOperator() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(MERCHANT_A);
    repository.save(MERCHANT_B);
    repository.save(AGENT_A1);

    ViewOrganizationsUseCase useCase = new ViewOrganizationsUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    ViewOrganizationsResult result = useCase.execute(ViewOrganizationsQuery.of(MERCHANT_A_OPERATOR));

    assertEquals(2, result.page().items().size());
    assertTrue(result.page().items().stream().anyMatch(o -> o.code().value().equals("MCH-A")));
    assertTrue(result.page().items().stream().anyMatch(o -> o.code().value().equals("AGT-A1")));
  }

  @Test
  void shouldRejectWhenActorLacksViewPermission() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(MERCHANT_A);

    ViewOrganizationsUseCase useCase = new ViewOrganizationsUseCase(repository, new PermissionChecker(new NoPermissionsProvider()), new NoOpAuditEventRepository());

    assertThrows(AccessDeniedException.class, () ->
        useCase.execute(ViewOrganizationsQuery.of(NO_PERMISSION_USER))
    );
  }

  @Test
  void shouldRejectAgentOnlyMembership() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(AGENT_A1);

    ViewOrganizationsUseCase useCase = new ViewOrganizationsUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    assertThrows(AccessDeniedException.class, () ->
        useCase.execute(ViewOrganizationsQuery.of(AGENT_ONLY_USER))
    );
  }

  @Test
  void shouldReturnAllowedTypesForPlatformAdmin() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);

    ViewOrganizationsUseCase useCase = new ViewOrganizationsUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    ViewOrganizationsResult result = useCase.execute(ViewOrganizationsQuery.of(PLATFORM_ADMIN));

    assertEquals(3, result.allowedTypes().size());
    assertTrue(result.allowedTypes().contains(OrganizationType.PLATFORM));
    assertTrue(result.allowedTypes().contains(OrganizationType.MERCHANT));
    assertTrue(result.allowedTypes().contains(OrganizationType.AGENT));
  }

  @Test
  void shouldReturnAllowedTypesForMerchantOperator() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(MERCHANT_A);
    repository.save(AGENT_A1);

    ViewOrganizationsUseCase useCase = new ViewOrganizationsUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    ViewOrganizationsResult result = useCase.execute(ViewOrganizationsQuery.of(MERCHANT_A_OPERATOR));

    assertEquals(2, result.allowedTypes().size());
    assertTrue(result.allowedTypes().contains(OrganizationType.MERCHANT));
    assertTrue(result.allowedTypes().contains(OrganizationType.AGENT));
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
    public List<Organization> findAll() {
      return new ArrayList<>(storage.values());
    }

    @Override
    public List<Organization> findByIdIncludingDescendants(OrganizationId id) {
      List<Organization> result = new ArrayList<>();
      Organization root = storage.get(id.value());
      if (root != null) {
        result.add(root);
        collectDescendants(id, result);
      }
      return result;
    }

    private void collectDescendants(OrganizationId parentId, List<Organization> result) {
      for (Organization org : storage.values()) {
        if (org.parentId() != null && org.parentId().equals(parentId)) {
          result.add(org);
          collectDescendants(org.id(), result);
        }
      }
    }

    @Override
    public boolean existsByCode(OrganizationCode code) {
      return storage.values().stream().anyMatch(o -> o.code().equals(code));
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
