package com.platform.tail.core.user.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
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

public final class CreateBackofficeUserUseCase
    extends AuthorizedUseCase<CreateBackofficeUserCommand, CreateBackofficeUserResult> {

  private final UserRepository userRepository;
  private final PasswordHasher passwordHasher;
  private final UuidGenerator uuidGenerator;
  private final PermissionChecker permissionChecker;

  public CreateBackofficeUserUseCase(
      UserRepository userRepository,
      PasswordHasher passwordHasher,
      UuidGenerator uuidGenerator,
      PermissionChecker permissionChecker
  ) {
    this.userRepository = Objects.requireNonNull(userRepository, "userRepository");
    this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
    this.uuidGenerator = Objects.requireNonNull(uuidGenerator, "uuidGenerator");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
  }

  @Override
  protected void authorize(CreateBackofficeUserCommand command) {
    permissionChecker.requirePermissionOnPlatform(command.actor(), Permission.USER_CREATE);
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
