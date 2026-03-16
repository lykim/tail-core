package com.platform.tail.core.user.application.command;

import com.platform.tail.core.user.domain.Username;

import java.util.Objects;

public record LoginCommand(Username username, String password) {
  public LoginCommand {
    Objects.requireNonNull(username, "username");
    Objects.requireNonNull(password, "password");
    if (password.isBlank()) {
      throw new IllegalArgumentException("Password must not be blank");
    }
  }
}
