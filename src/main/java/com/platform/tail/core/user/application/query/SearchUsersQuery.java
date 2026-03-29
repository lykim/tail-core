package com.platform.tail.core.user.application.query;

import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record SearchUsersQuery(
    String usernamePrefix,
    int limit,
    AuthenticatedUser actor
) {
  public SearchUsersQuery {
    Objects.requireNonNull(usernamePrefix, "usernamePrefix");
    Objects.requireNonNull(actor, "actor");
    if (limit <= 0 || limit > 50) {
      throw new IllegalArgumentException("limit must be between 1 and 50");
    }
  }
}
