package com.platform.tail.core.user.application.command;

import com.platform.tail.core.user.domain.AuthenticatedUser;
import com.platform.tail.core.user.domain.UserStatus;
import com.platform.tail.core.user.domain.Username;

import java.util.Objects;

public record CreateBackofficeUserCommand(
    Username username,
    String plainPassword,
    UserStatus status,
    AuthenticatedUser actor
) {
  public CreateBackofficeUserCommand {
    Objects.requireNonNull(username, "username");
    Objects.requireNonNull(plainPassword, "plainPassword");
    Objects.requireNonNull(status, "status");
    Objects.requireNonNull(actor, "actor");
  }
}
