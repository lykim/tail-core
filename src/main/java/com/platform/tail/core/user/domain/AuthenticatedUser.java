package com.platform.tail.core.user.domain;

import java.util.List;
import java.util.Objects;

public record AuthenticatedUser(UserId userId, Username username, List<ActorMembership> memberships) {
  public AuthenticatedUser {
    Objects.requireNonNull(userId, "userId");
    Objects.requireNonNull(username, "username");
    memberships = memberships == null ? List.of() : List.copyOf(memberships);
  }

  public AuthenticatedUser(UserId userId, Username username) {
    this(userId, username, List.of());
  }
}
