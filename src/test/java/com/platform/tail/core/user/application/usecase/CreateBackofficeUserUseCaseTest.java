package com.platform.tail.core.user.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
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
import com.platform.tail.core.user.application.command.CreateBackofficeUserCommand;
import com.platform.tail.core.user.application.command.CreateBackofficeUserCommand.MembershipAssignment;
import com.platform.tail.core.user.application.result.CreateBackofficeUserResult;
import com.platform.tail.core.user.domain.ActorMembership;
import com.platform.tail.core.user.domain.AuthenticatedUser;
import com.platform.tail.core.user.domain.PasswordHash;
import com.platform.tail.core.user.domain.User;
import com.platform.tail.core.user.domain.UserId;
import com.platform.tail.core.user.domain.UserStatus;
import com.platform.tail.core.user.domain.Username;
import com.platform.tail.core.user.outport.PasswordHasher;
import com.platform.tail.core.user.outport.UserRepository;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class CreateBackofficeUserUseCaseTest {

  private static final OrganizationId PLATFORM_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000001"));
  private static final OrganizationId MERCHANT_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000002"));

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

  private static final UUID GENERATED_ID = UUID.fromString("00000000-0000-0000-0000-000000000099");

  @Test
  void shouldCreateUserWithMembershipsSuccessfully() {
    InMemoryUserRepository userRepository = new InMemoryUserRepository();
    InMemoryOrganizationRepository orgRepository = new InMemoryOrganizationRepository();
    InMemoryMembershipRepository membershipRepository = new InMemoryMembershipRepository();

    // Seed organizations
    orgRepository.save(new Organization(PLATFORM_ID, OrganizationType.PLATFORM, null,
        OrganizationName.of("Platform"), OrganizationCode.of("PLATFORM"), OrganizationStatus.ACTIVE));
    orgRepository.save(new Organization(MERCHANT_ID, OrganizationType.MERCHANT, PLATFORM_ID,
        OrganizationName.of("Merchant"), OrganizationCode.of("MCH-001"), OrganizationStatus.ACTIVE));

    CreateBackofficeUserUseCase useCase = new CreateBackofficeUserUseCase(
        userRepository,
        new StubPasswordHasher(),
        () -> GENERATED_ID,
        new PermissionChecker(new AllPermissionsProvider()),
        orgRepository,
        membershipRepository,
        new NoOpAuditEventRepository()
    );

    CreateBackofficeUserResult result = useCase.execute(new CreateBackofficeUserCommand(
        Username.of("newuser"),
        "password123",
        UserStatus.ACTIVE,
        List.of(new MembershipAssignment(MERCHANT_ID, MembershipRole.OPERATOR)),
        PLATFORM_ADMIN
    ));

    assertNotNull(result);
    assertEquals(GENERATED_ID, result.userId().value());
    assertEquals("newuser", result.username().value());
    assertEquals(UserStatus.ACTIVE, result.status());
    assertFalse(result.memberships().isEmpty());
    assertEquals(1, result.memberships().size());
    assertEquals(MERCHANT_ID, result.memberships().get(0).organizationId());
    assertEquals(MembershipRole.OPERATOR, result.memberships().get(0).role());
  }

  @Test
  void shouldRejectDuplicateUsername() {
    InMemoryUserRepository userRepository = new InMemoryUserRepository();
    InMemoryOrganizationRepository orgRepository = new InMemoryOrganizationRepository();
    InMemoryMembershipRepository membershipRepository = new InMemoryMembershipRepository();

    userRepository.save(new User(
        UserId.of(UUID.randomUUID()),
        Username.of("existing"),
        PasswordHash.of("HASH"),
        UserStatus.ACTIVE
    ));
    orgRepository.save(new Organization(MERCHANT_ID, OrganizationType.MERCHANT, PLATFORM_ID,
        OrganizationName.of("Merchant"), OrganizationCode.of("MCH-001"), OrganizationStatus.ACTIVE));

    CreateBackofficeUserUseCase useCase = new CreateBackofficeUserUseCase(
        userRepository,
        new StubPasswordHasher(),
        () -> GENERATED_ID,
        new PermissionChecker(new AllPermissionsProvider()),
        orgRepository,
        membershipRepository,
        new NoOpAuditEventRepository()
    );

    assertThrows(IllegalArgumentException.class, () ->
        useCase.execute(new CreateBackofficeUserCommand(
            Username.of("existing"),
            "password123",
            UserStatus.ACTIVE,
            List.of(new MembershipAssignment(MERCHANT_ID, MembershipRole.OPERATOR)),
            PLATFORM_ADMIN
        ))
    );
  }

  @Test
  void shouldRejectWhenActorLacksPermission() {
    InMemoryUserRepository userRepository = new InMemoryUserRepository();
    InMemoryOrganizationRepository orgRepository = new InMemoryOrganizationRepository();
    InMemoryMembershipRepository membershipRepository = new InMemoryMembershipRepository();

    orgRepository.save(new Organization(MERCHANT_ID, OrganizationType.MERCHANT, PLATFORM_ID,
        OrganizationName.of("Merchant"), OrganizationCode.of("MCH-001"), OrganizationStatus.ACTIVE));

    CreateBackofficeUserUseCase useCase = new CreateBackofficeUserUseCase(
        userRepository,
        new StubPasswordHasher(),
        () -> GENERATED_ID,
        new PermissionChecker(new NoPermissionsProvider()),
        orgRepository,
        membershipRepository,
        new NoOpAuditEventRepository()
    );

    assertThrows(AccessDeniedException.class, () ->
        useCase.execute(new CreateBackofficeUserCommand(
            Username.of("newuser"),
            "password123",
            UserStatus.ACTIVE,
            List.of(new MembershipAssignment(MERCHANT_ID, MembershipRole.OPERATOR)),
            MERCHANT_OPERATOR
        ))
    );
  }

  @Test
  void shouldRejectMembershipOutOfScope() {
    InMemoryUserRepository userRepository = new InMemoryUserRepository();
    InMemoryOrganizationRepository orgRepository = new InMemoryOrganizationRepository();
    InMemoryMembershipRepository membershipRepository = new InMemoryMembershipRepository();

    OrganizationId otherMerchantId = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000003"));
    orgRepository.save(new Organization(MERCHANT_ID, OrganizationType.MERCHANT, PLATFORM_ID,
        OrganizationName.of("Merchant"), OrganizationCode.of("MCH-001"), OrganizationStatus.ACTIVE));
    orgRepository.save(new Organization(otherMerchantId, OrganizationType.MERCHANT, PLATFORM_ID,
        OrganizationName.of("Other Merchant"), OrganizationCode.of("MCH-002"), OrganizationStatus.ACTIVE));

    // Merchant admin can only assign to their own merchant and descendants
    AuthenticatedUser merchantAdmin = new AuthenticatedUser(
        UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000030")),
        Username.of("merchant.admin"),
        List.of(new ActorMembership(MERCHANT_ID, OrganizationType.MERCHANT, MembershipRole.ADMIN))
    );

    CreateBackofficeUserUseCase useCase = new CreateBackofficeUserUseCase(
        userRepository,
        new StubPasswordHasher(),
        () -> GENERATED_ID,
        new PermissionChecker(new AllPermissionsProvider()),
        orgRepository,
        membershipRepository,
        new NoOpAuditEventRepository()
    );

    // Try to assign to another merchant - should fail
    assertThrows(IllegalArgumentException.class, () ->
        useCase.execute(new CreateBackofficeUserCommand(
            Username.of("newuser"),
            "password123",
            UserStatus.ACTIVE,
            List.of(new MembershipAssignment(otherMerchantId, MembershipRole.OPERATOR)),
            merchantAdmin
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

  private static final class StubPasswordHasher implements PasswordHasher {
    @Override
    public PasswordHash hash(String plainPassword) {
      return PasswordHash.of("HASHED_" + plainPassword);
    }

    @Override
    public boolean matches(String plainPassword, PasswordHash passwordHash) {
      return true;
    }
  }

  private static final class InMemoryUserRepository implements UserRepository {
    private final Map<String, User> storage = new HashMap<>();

    @Override
    public Optional<User> findByUsername(Username username) {
      return Optional.ofNullable(storage.get(username.value()));
    }

    @Override
    public boolean existsByUsername(Username username) {
      return storage.containsKey(username.value());
    }

    @Override
    public User save(User user) {
      storage.put(user.username().value(), user);
      return user;
    }

    @Override
    public java.util.List<User> searchByUsernamePrefix(String usernamePrefix, int limit) {
      return java.util.List.of();
    }

    @Override
    public java.util.List<User> searchByUsernameInOrganizations(String usernamePrefix, java.util.List<OrganizationId> organizationIds, int limit) {
      return java.util.List.of();
    }
  }

  private static final class InMemoryOrganizationRepository implements OrganizationRepository {
    private final Map<OrganizationId, Organization> storage = new HashMap<>();

    @Override
    public Optional<Organization> findById(OrganizationId id) {
      return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Organization> findAll() {
      return new ArrayList<>(storage.values());
    }

    @Override
    public List<Organization> findByIdIncludingDescendants(OrganizationId id) {
      List<Organization> result = new ArrayList<>();
      Organization org = storage.get(id);
      if (org != null) {
        result.add(org);
        for (Organization o : storage.values()) {
          if (id.equals(o.parentId())) {
            result.add(o);
          }
        }
      }
      return result;
    }

    @Override
    public boolean existsByCode(com.platform.tail.core.organization.domain.OrganizationCode code) {
      return storage.values().stream().anyMatch(o -> o.code().equals(code));
    }

    @Override
    public Organization save(Organization organization) {
      storage.put(organization.id(), organization);
      return organization;
    }

    @Override
    public Optional<Organization> findPlatform() {
      return storage.values().stream()
          .filter(o -> o.type() == OrganizationType.PLATFORM)
          .findFirst();
    }

    @Override
    public boolean isEqualOrDescendant(OrganizationId targetId, OrganizationId ancestorId) {
      if (targetId.equals(ancestorId)) return true;
      Organization target = storage.get(targetId);
      while (target != null && target.parentId() != null) {
        if (target.parentId().equals(ancestorId)) return true;
        target = storage.get(target.parentId());
      }
      return false;
    }
  }

  private static final class InMemoryMembershipRepository implements MembershipRepository {
    private final Map<MembershipId, Membership> storage = new HashMap<>();

    @Override
    public Optional<Membership> findById(MembershipId id) {
      return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Membership> findByUserId(UserId userId) {
      return storage.values().stream()
          .filter(m -> m.userId().equals(userId))
          .toList();
    }

    @Override
    public Membership save(Membership membership) {
      storage.put(membership.id(), membership);
      return membership;
    }

    @Override
    public boolean existsByUserIdAndOrganizationId(UserId userId, OrganizationId organizationId) {
      return storage.values().stream()
          .anyMatch(m -> m.userId().equals(userId) && m.organizationId().equals(organizationId));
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
}
