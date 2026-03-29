package com.platform.tail.core.audit.application.query;

import java.time.Instant;

public record AuditTrailFilter(
    String action,
    String targetType,
    String targetId,
    String actorUsername,
    Instant fromDate,
    Instant toDate
) {
  public static AuditTrailFilter empty() {
    return new AuditTrailFilter(null, null, null, null, null, null);
  }

  public boolean hasAction() {
    return action != null && !action.isBlank();
  }

  public boolean hasTargetType() {
    return targetType != null && !targetType.isBlank();
  }

  public boolean hasTargetId() {
    return targetId != null && !targetId.isBlank();
  }

  public boolean hasActorUsername() {
    return actorUsername != null && !actorUsername.isBlank();
  }

  public boolean hasFromDate() {
    return fromDate != null;
  }

  public boolean hasToDate() {
    return toDate != null;
  }
}
