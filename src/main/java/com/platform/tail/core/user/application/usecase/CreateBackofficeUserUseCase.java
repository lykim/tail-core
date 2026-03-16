package com.platform.tail.core.user.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.shared.outport.UuidGenerator;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.application.command.CreateBackofficeUserCommand;
import com.platform.tail.core.user.application.result.CreateBackofficeUserResult;
import com.platform.tail.core.user.domain.PasswordHash;
import com.platform.tail.core.user.domain.User;
import com.platform.tail.core.user.domain.UserId;
import com.platform.tail.core.user.outport.PasswordHasher;
import com.platform.tail.core.user.outport.UserRepository;

import java.util.Objects;
import java.util.Set;

public final class CreateBackofficeUserUseCase
    extends AuthorizedUseCase<CreateBackofficeUserCommand, CreateBackofficeUserResult> {

  private final UserRepository userRepository;
  private final PasswordHasher passwordHasher;
  private final UuidGenerator uuidGenerator;
  private final RolePermissionProvider rolePermissionProvider;

  public CreateBackofficeUserUseCase(
      UserRepository userRepository,
      PasswordHasher passwordHasher,
      UuidGenerator uuidGenerator,
      RolePermissionProvider rolePermissionProvider
  ) {
    this.userRepository = Objects.requireNonNull(userRepository, "userRepository");
    this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
    this.uuidGenerator = Objects.requireNonNull(uuidGenerator, "uuidGenerator");
    this.rolePermissionProvider = Objects.requireNonNull(rolePermissionProvider, "rolePermissionProvider");
  }

  @Override
  protected void authorize(CreateBackofficeUserCommand command) {
    boolean authorized = command.actor().memberships().stream()
        .filter(m -> m.organizationType() == OrganizationType.PLATFORM)
        .anyMatch(m -> {
          Set<Permission> permissions = rolePermissionProvider.getPermissions(m.role(), m.organizationType());
          return permissions.contains(Permission.USER_CREATE);
        });

    if (!authorized) {
      throw new AccessDeniedException("Requires permission user.create on platform");
    }
  }

  @Override
  protected CreateBackofficeUserResult doExecute(CreateBackofficeUserCommand command) {
    if (userRepository.existsByUsername(command.username())) {
      throw new IllegalArgumentException("Username already exists: " + command.username().value());
    }

    UserId userId = UserId.of(uuidGenerator.generate());
    PasswordHash passwordHash = passwordHasher.hash(command.plainPassword());

    User user = new User(userId, command.username(), passwordHash, command.status());
    userRepository.save(user);

    return new CreateBackofficeUserResult(userId, command.username(), command.status());
  }
}
