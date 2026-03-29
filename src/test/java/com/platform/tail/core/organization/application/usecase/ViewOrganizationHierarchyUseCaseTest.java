package com.platform.tail.core.organization.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.organization.application.query.ViewOrganizationHierarchyQuery;
import com.platform.tail.core.organization.application.result.ViewOrganizationHierarchyResult;
import com.platform.tail.core.organization.application.result.ViewOrganizationHierarchyResult.OrganizationNode;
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

final class ViewOrganizationHierarchyUseCaseTest {

  private static final OrganizationId PLATFORM_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000001"));
  private static final OrganizationId MERCHANT_A_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000002"));
  private static final OrganizationId MERCHANT_B_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000003"));
  private static final OrganizationId AGENT_A1_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000004"));
  private static final OrganizationId AGENT_A2_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000005"));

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
  private static final Organization AGENT_A2 = new Organization(
      AGENT_A2_ID, OrganizationType.AGENT, MERCHANT_A_ID,
      OrganizationName.of("Agent A2"), OrganizationCode.of("AGT-A2"), OrganizationStatus.ACTIVE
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

  @Test
  void shouldReturnFullHierarchyForPlatformAdmin() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(MERCHANT_A);
    repository.save(MERCHANT_B);
    repository.save(AGENT_A1);
    repository.save(AGENT_A2);

    ViewOrganizationHierarchyUseCase useCase = new ViewOrganizationHierarchyUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    ViewOrganizationHierarchyResult result = useCase.execute(new ViewOrganizationHierarchyQuery(null, PLATFORM_ADMIN));

    assertEquals(1, result.nodes().size());
    OrganizationNode platformNode = result.nodes().get(0);
    assertEquals("PLATFORM", platformNode.organization().code().value());
    assertEquals(2, platformNode.children().size());
  }

  @Test
  void shouldReturnHierarchyFromSpecificRoot() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(MERCHANT_A);
    repository.save(AGENT_A1);
    repository.save(AGENT_A2);

    ViewOrganizationHierarchyUseCase useCase = new ViewOrganizationHierarchyUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    ViewOrganizationHierarchyResult result = useCase.execute(
        new ViewOrganizationHierarchyQuery(MERCHANT_A_ID, PLATFORM_ADMIN)
    );

    assertEquals(1, result.nodes().size());
    OrganizationNode merchantNode = result.nodes().get(0);
    assertEquals("MCH-A", merchantNode.organization().code().value());
    assertEquals(2, merchantNode.children().size());
  }

  @Test
  void shouldReturnScopedHierarchyForMerchantOperator() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(MERCHANT_A);
    repository.save(MERCHANT_B);
    repository.save(AGENT_A1);

    ViewOrganizationHierarchyUseCase useCase = new ViewOrganizationHierarchyUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    ViewOrganizationHierarchyResult result = useCase.execute(
        new ViewOrganizationHierarchyQuery(null, MERCHANT_A_OPERATOR)
    );

    assertEquals(1, result.nodes().size());
    OrganizationNode merchantNode = result.nodes().get(0);
    assertEquals("MCH-A", merchantNode.organization().code().value());
    assertEquals(1, merchantNode.children().size());
  }

  @Test
  void shouldRejectWhenRootOutsideScope() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(PLATFORM);
    repository.save(MERCHANT_A);
    repository.save(MERCHANT_B);

    ViewOrganizationHierarchyUseCase useCase = new ViewOrganizationHierarchyUseCase(repository, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository());

    assertThrows(AccessDeniedException.class, () ->
        useCase.execute(new ViewOrganizationHierarchyQuery(MERCHANT_B_ID, MERCHANT_A_OPERATOR))
    );
  }

  @Test
  void shouldRejectWhenActorLacksPermission() {
    InMemoryOrganizationRepository repository = new InMemoryOrganizationRepository();
    repository.save(MERCHANT_A);

    ViewOrganizationHierarchyUseCase useCase = new ViewOrganizationHierarchyUseCase(repository, new PermissionChecker(new NoPermissionsProvider()), new NoOpAuditEventRepository());

    assertThrows(AccessDeniedException.class, () ->
        useCase.execute(new ViewOrganizationHierarchyQuery(null, MERCHANT_A_OPERATOR))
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
