package com.platform.tail.core.user.application.result;

import com.platform.tail.core.user.domain.UserId;
import com.platform.tail.core.user.domain.UserStatus;
import com.platform.tail.core.user.domain.Username;

import java.util.Objects;

public record CreateBackofficeUserResult(
    UserId userId,
    Username username,
    UserStatus status
) {
  public CreateBackofficeUserResult {
    Objects.requireNonNull(userId, "userId");
    Objects.requireNonNull(username, "username");
    Objects.requireNonNull(status, "status");
  }
}
