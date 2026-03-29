package com.platform.tail.core.user.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.membership.domain.Membership;
import com.platform.tail.core.membership.domain.MembershipId;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.membership.outport.MembershipRepository;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationCode;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.user.application.command.LoginCommand;
import com.platform.tail.core.user.application.exception.InvalidCredentialsException;
import com.platform.tail.core.user.application.result.LoginResult;
import com.platform.tail.core.user.domain.AuthenticatedUser;
import com.platform.tail.core.user.domain.PasswordHash;
import com.platform.tail.core.user.domain.User;
import com.platform.tail.core.user.domain.UserId;
import com.platform.tail.core.user.domain.UserStatus;
import com.platform.tail.core.user.domain.Username;
import com.platform.tail.core.user.outport.JwtTokenService;
import com.platform.tail.core.user.outport.PasswordHasher;
import com.platform.tail.core.user.outport.UserRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class LoginUseCaseTest {

  private static final EmptyMembershipRepository EMPTY_MEMBERSHIP_REPO = new EmptyMembershipRepository();
  private static final EmptyOrganizationRepository EMPTY_ORG_REPO = new EmptyOrganizationRepository();
  private static final EmptyRolePermissionProvider EMPTY_PERMISSION_PROVIDER = new EmptyRolePermissionProvider();

  @Test
  void shouldReturnTokenWhenCredentialsAreValid() {
    Username username = Username.of("admin");
    User user = new User(
        UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010")),
        username,
        PasswordHash.of("HASH"),
        UserStatus.ACTIVE
    );

    LoginUseCase useCase = new LoginUseCase(
        new StubUserRepository(user),
        new StubPasswordHasher(true),
        new StubJwtTokenService("TOKEN"),
        EMPTY_MEMBERSHIP_REPO,
        EMPTY_ORG_REPO,
        EMPTY_PERMISSION_PROVIDER
    );

    LoginResult result = useCase.execute(new LoginCommand(username, "admin123"));

    assertNotNull(result);
    assertEquals("TOKEN", result.accessToken());
  }

  @Test
  void shouldRejectWhenUserDoesNotExist() {
    LoginUseCase useCase = new LoginUseCase(
        new EmptyUserRepository(),
        new StubPasswordHasher(true),
        new StubJwtTokenService("TOKEN"),
        EMPTY_MEMBERSHIP_REPO,
        EMPTY_ORG_REPO,
        EMPTY_PERMISSION_PROVIDER
    );

    assertThrows(InvalidCredentialsException.class, () -> useCase.execute(
        new LoginCommand(Username.of("missing"), "x")
    ));
  }

  @Test
  void shouldRejectWhenUserIsDisabled() {
    Username username = Username.of("admin");
    User user = new User(
        UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010")),
        username,
        PasswordHash.of("HASH"),
        UserStatus.DISABLED
    );

    LoginUseCase useCase = new LoginUseCase(
        new StubUserRepository(user),
        new StubPasswordHasher(true),
        new StubJwtTokenService("TOKEN"),
        EMPTY_MEMBERSHIP_REPO,
        EMPTY_ORG_REPO,
        EMPTY_PERMISSION_PROVIDER
    );

    assertThrows(InvalidCredentialsException.class, () -> useCase.execute(
        new LoginCommand(username, "admin123")
    ));
  }

  @Test
  void shouldRejectWhenPasswordDoesNotMatch() {
    Username username = Username.of("admin");
    User user = new User(
        UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010")),
        username,
        PasswordHash.of("HASH"),
        UserStatus.ACTIVE
    );

    LoginUseCase useCase = new LoginUseCase(
        new StubUserRepository(user),
        new StubPasswordHasher(false),
        new StubJwtTokenService("TOKEN"),
        EMPTY_MEMBERSHIP_REPO,
        EMPTY_ORG_REPO,
        EMPTY_PERMISSION_PROVIDER
    );

    assertThrows(InvalidCredentialsException.class, () -> useCase.execute(
        new LoginCommand(username, "wrong")
    ));
  }

  private record StubUserRepository(User user) implements UserRepository {
    @Override
    public Optional<User> findByUsername(Username username) {
      return user.username().equals(username) ? Optional.of(user) : Optional.empty();
    }

    @Override
    public boolean existsByUsername(Username username) {
      return user.username().equals(username);
    }

    @Override
    public User save(User user) {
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

  private static final class EmptyUserRepository implements UserRepository {
    @Override
    public Optional<User> findByUsername(Username username) {
      return Optional.empty();
    }

    @Override
    public boolean existsByUsername(Username username) {
      return false;
    }

    @Override
    public User save(User user) {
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

  private record StubPasswordHasher(boolean matches) implements PasswordHasher {
    @Override
    public PasswordHash hash(String plainPassword) {
      return PasswordHash.of("HASH");
    }

    @Override
    public boolean matches(String plainPassword, PasswordHash passwordHash) {
      return matches;
    }
  }

  private record StubJwtTokenService(String token) implements JwtTokenService {
    @Override
    public String issue(AuthenticatedUser user) {
      return token;
    }

    @Override
    public Optional<AuthenticatedUser> verify(String token) {
      return Optional.empty();
    }
  }

  private static final class EmptyMembershipRepository implements MembershipRepository {
    @Override
    public List<Membership> findByUserId(UserId userId) {
      return List.of();
    }

    @Override
    public Optional<Membership> findById(MembershipId id) {
      return Optional.empty();
    }

    @Override
    public boolean existsByUserIdAndOrganizationId(UserId userId, OrganizationId organizationId) {
      return false;
    }

    @Override
    public Membership save(Membership membership) {
      return membership;
    }

    @Override
    public void deleteByUserId(UserId userId) {}

    @Override
    public java.util.List<UserId> findUserIdsByOrganizationIds(java.util.List<OrganizationId> organizationIds) {
      return java.util.List.of();
    }
  }

  private static final class EmptyOrganizationRepository implements OrganizationRepository {
    @Override
    public Optional<Organization> findById(OrganizationId id) {
      return Optional.empty();
    }

    @Override
    public Optional<Organization> findPlatform() {
      return Optional.empty();
    }

    @Override
    public boolean existsByCode(OrganizationCode code) {
      return false;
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
      return false;
    }

    @Override
    public Organization save(Organization organization) {
      return organization;
    }
  }

  private static final class EmptyRolePermissionProvider implements RolePermissionProvider {
    @Override
    public Set<Permission> getPermissions(MembershipRole role, OrganizationType organizationType) {
      return Set.of();
    }
  }
}
