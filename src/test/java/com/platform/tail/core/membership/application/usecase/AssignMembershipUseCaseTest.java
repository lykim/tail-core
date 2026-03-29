package com.platform.tail.core.membership.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.membership.application.command.AssignMembershipCommand;
import com.platform.tail.core.membership.application.result.AssignMembershipResult;
import com.platform.tail.core.membership.domain.Membership;
import com.platform.tail.core.membership.domain.MembershipId;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.membership.domain.MembershipStatus;
import com.platform.tail.core.membership.outport.MembershipRepository;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class AssignMembershipUseCaseTest {

  private static final OrganizationId PLATFORM_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000001"));
  private static final OrganizationId MERCHANT_A_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000002"));
  private static final OrganizationId AGENT_A1_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000003"));

  private static final Organization PLATFORM = new Organization(
      PLATFORM_ID, OrganizationType.PLATFORM, null,
      OrganizationName.of("Platform"), OrganizationCode.of("PLATFORM"), OrganizationStatus.ACTIVE
  );
  private static final Organization MERCHANT_A = new Organization(
      MERCHANT_A_ID, OrganizationType.MERCHANT, PLATFORM_ID,
      OrganizationName.of("Merchant A"), OrganizationCode.of("MCH-A"), OrganizationStatus.ACTIVE
  );
  private static final Organization AGENT_A1 = new Organization(
      AGENT_A1_ID, OrganizationType.AGENT, MERCHANT_A_ID,
      OrganizationName.of("Agent A1"), OrganizationCode.of("AGT-A1"), OrganizationStatus.ACTIVE
  );

  private static final UserId TARGET_USER_ID = UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000050"));
  private static final UUID GENERATED_ID = UUID.fromString("00000000-0000-0000-0000-000000000099");

  private static final AuthenticatedUser PLATFORM_ADMIN = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010")),
      Username.of("admin"),
      List.of(new ActorMembership(PLATFORM_ID, OrganizationType.PLATFORM, MembershipRole.ADMIN))
  );

  private static final AuthenticatedUser MERCHANT_ADMIN = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000020")),
      Username.of("merchant.admin"),
      List.of(new ActorMembership(MERCHANT_A_ID, OrganizationType.MERCHANT, MembershipRole.ADMIN))
  );

  @Test
  void shouldAssignMembershipSuccessfully() {
    InMemoryOrganizationRepository orgRepo = new InMemoryOrganizationRepository();
    orgRepo.save(PLATFORM);
    orgRepo.save(MERCHANT_A);

    InMemoryMembershipRepository membershipRepo = new InMemoryMembershipRepository();

    AssignMembershipUseCase useCase = new AssignMembershipUseCase(
        membershipRepo, orgRepo, () -> GENERATED_ID, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository()
    );

    AssignMembershipResult result = useCase.execute(new AssignMembershipCommand(
        TARGET_USER_ID, MERCHANT_A_ID, MembershipRole.OPERATOR, MembershipStatus.ACTIVE, PLATFORM_ADMIN
    ));

    assertNotNull(result);
    assertEquals(GENERATED_ID, result.membershipId().value());
    assertEquals(TARGET_USER_ID, result.userId());
    assertEquals(MERCHANT_A_ID, result.organizationId());
    assertEquals(MembershipRole.OPERATOR, result.role());
  }

  @Test
  void shouldRejectMerchantAdminFromAssigningMembership() {
    InMemoryOrganizationRepository orgRepo = new InMemoryOrganizationRepository();
    orgRepo.save(PLATFORM);
    orgRepo.save(MERCHANT_A);
    orgRepo.save(AGENT_A1);

    InMemoryMembershipRepository membershipRepo = new InMemoryMembershipRepository();

    AssignMembershipUseCase useCase = new AssignMembershipUseCase(
        membershipRepo, orgRepo, () -> GENERATED_ID, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository()
    );

    assertThrows(AccessDeniedException.class, () ->
        useCase.execute(new AssignMembershipCommand(
            TARGET_USER_ID, AGENT_A1_ID, MembershipRole.OPERATOR, MembershipStatus.ACTIVE, MERCHANT_ADMIN
        ))
    );
  }

  @Test
  void shouldRejectDuplicateMembership() {
    InMemoryOrganizationRepository orgRepo = new InMemoryOrganizationRepository();
    orgRepo.save(MERCHANT_A);

    InMemoryMembershipRepository membershipRepo = new InMemoryMembershipRepository();
    membershipRepo.save(new Membership(
        MembershipId.of(UUID.randomUUID()),
        TARGET_USER_ID, MERCHANT_A_ID, MembershipRole.OPERATOR, MembershipStatus.ACTIVE
    ));

    AssignMembershipUseCase useCase = new AssignMembershipUseCase(
        membershipRepo, orgRepo, () -> GENERATED_ID, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository()
    );

    assertThrows(IllegalArgumentException.class, () ->
        useCase.execute(new AssignMembershipCommand(
            TARGET_USER_ID, MERCHANT_A_ID, MembershipRole.ADMIN, MembershipStatus.ACTIVE, PLATFORM_ADMIN
        ))
    );
  }

  @Test
  void shouldRejectWhenActorLacksPermission() {
    InMemoryOrganizationRepository orgRepo = new InMemoryOrganizationRepository();
    orgRepo.save(MERCHANT_A);

    InMemoryMembershipRepository membershipRepo = new InMemoryMembershipRepository();

    AssignMembershipUseCase useCase = new AssignMembershipUseCase(
        membershipRepo, orgRepo, () -> GENERATED_ID, new PermissionChecker(new NoPermissionsProvider()), new NoOpAuditEventRepository()
    );

    assertThrows(AccessDeniedException.class, () ->
        useCase.execute(new AssignMembershipCommand(
            TARGET_USER_ID, MERCHANT_A_ID, MembershipRole.OPERATOR, MembershipStatus.ACTIVE, MERCHANT_ADMIN
        ))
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

  private static final class InMemoryMembershipRepository implements MembershipRepository {
    private final Map<UUID, Membership> storage = new HashMap<>();

    @Override
    public List<Membership> findByUserId(UserId userId) {
      return storage.values().stream().filter(m -> m.userId().equals(userId)).toList();
    }

    @Override
    public Optional<Membership> findById(MembershipId id) {
      return Optional.ofNullable(storage.get(id.value()));
    }

    @Override
    public boolean existsByUserIdAndOrganizationId(UserId userId, OrganizationId organizationId) {
      return storage.values().stream()
          .anyMatch(m -> m.userId().equals(userId) && m.organizationId().equals(organizationId));
    }

    @Override
    public Membership save(Membership membership) {
      storage.put(membership.id().value(), membership);
      return membership;
    }

    @Override
    public void deleteByUserId(UserId userId) {
      storage.entrySet().removeIf(e -> e.getValue().userId().equals(userId));
    }

    @Override
    public java.util.List<UserId> findUserIdsByOrganizationIds(java.util.List<OrganizationId> organizationIds) {
      return java.util.List.of();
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
      return storage.values().stream().filter(o -> o.type() == OrganizationType.PLATFORM).findFirst();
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
      if (ancestorId.equals(targetId)) return true;
      Organization current = storage.get(targetId.value());
      while (current != null && current.parentId() != null) {
        if (current.parentId().equals(ancestorId)) return true;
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
