package com.platform.tail.core.audit.domain;

import java.util.Objects;

public record ActorInfo(
    String userId,
    String username,
    String organizationType,
    String organizationId,
    String role
) {
  public ActorInfo {
    Objects.requireNonNull(userId, "userId");
    Objects.requireNonNull(username, "username");
  }
}
