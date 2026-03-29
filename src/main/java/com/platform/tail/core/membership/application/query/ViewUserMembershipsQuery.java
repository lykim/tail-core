package com.platform.tail.core.membership.application.query;

import com.platform.tail.core.user.domain.AuthenticatedUser;
import com.platform.tail.core.user.domain.UserId;

import java.util.Objects;

public record ViewUserMembershipsQuery(
    UserId targetUserId,
    AuthenticatedUser actor
) {
  public ViewUserMembershipsQuery {
    Objects.requireNonNull(targetUserId, "targetUserId");
    Objects.requireNonNull(actor, "actor");
  }
}
