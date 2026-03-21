package com.platform.tail.core.user.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.user.application.command.CreateBackofficeUserCommand;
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
  void shouldCreateUserSuccessfully() {
    InMemoryUserRepository repository = new InMemoryUserRepository();
    CreateBackofficeUserUseCase useCase = new CreateBackofficeUserUseCase(
        repository,
        new StubPasswordHasher(),
        () -> GENERATED_ID,
        new PermissionChecker(new AllPermissionsProvider())
    );

    CreateBackofficeUserResult result = useCase.execute(new CreateBackofficeUserCommand(
        Username.of("newuser"),
        "password123",
        UserStatus.ACTIVE,
        PLATFORM_ADMIN
    ));

    assertNotNull(result);
    assertEquals(GENERATED_ID, result.userId().value());
    assertEquals("newuser", result.username().value());
    assertEquals(UserStatus.ACTIVE, result.status());
  }

  @Test
  void shouldRejectDuplicateUsername() {
    InMemoryUserRepository repository = new InMemoryUserRepository();
    repository.save(new User(
        UserId.of(UUID.randomUUID()),
        Username.of("existing"),
        PasswordHash.of("HASH"),
        UserStatus.ACTIVE
    ));

    CreateBackofficeUserUseCase useCase = new CreateBackofficeUserUseCase(
        repository,
        new StubPasswordHasher(),
        () -> GENERATED_ID,
        new PermissionChecker(new AllPermissionsProvider())
    );

    assertThrows(IllegalArgumentException.class, () ->
        useCase.execute(new CreateBackofficeUserCommand(
            Username.of("existing"),
            "password123",
            UserStatus.ACTIVE,
            PLATFORM_ADMIN
        ))
    );
  }

  @Test
  void shouldRejectWhenActorLacksPermission() {
    InMemoryUserRepository repository = new InMemoryUserRepository();
    CreateBackofficeUserUseCase useCase = new CreateBackofficeUserUseCase(
        repository,
        new StubPasswordHasher(),
        () -> GENERATED_ID,
        new PermissionChecker(new NoPermissionsProvider())
    );

    assertThrows(AccessDeniedException.class, () ->
        useCase.execute(new CreateBackofficeUserCommand(
            Username.of("newuser"),
            "password123",
            UserStatus.ACTIVE,
            MERCHANT_OPERATOR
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
  }
}
