package com.platform.tail.core.audit.domain;

import java.time.Instant;
import java.util.Objects;

public record AuditEvent(
    ActorInfo actor,
    String action,
    String targetType,
    String targetId,
    Object before,
    Object after,
    Instant timestamp
) {
  public AuditEvent {
    Objects.requireNonNull(actor, "actor");
    Objects.requireNonNull(action, "action");
    Objects.requireNonNull(targetType, "targetType");
    Objects.requireNonNull(targetId, "targetId");
    Objects.requireNonNull(timestamp, "timestamp");
  }
}
