package com.platform.tail.core.user.application.result;

import com.platform.tail.core.user.domain.User;

import java.util.List;
import java.util.Objects;

public record SearchUsersResult(List<User> users) {
  public SearchUsersResult {
    Objects.requireNonNull(users, "users");
  }
}
