package com.platform.tail.core.membership.domain;

import java.util.Objects;
import java.util.UUID;

public record MembershipId(UUID value) {
  public MembershipId {
    Objects.requireNonNull(value, "value");
  }

  public static MembershipId of(UUID value) {
    return new MembershipId(value);
  }
}
