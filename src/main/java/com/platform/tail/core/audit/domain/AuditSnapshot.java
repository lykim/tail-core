package com.platform.tail.core.audit.domain;

import java.util.Objects;

/**
 * Captures audit data for persistence, separate from use case result.
 * This ensures audit trail data is independent of presentation layer concerns.
 *
 * @param targetId   The ID of the entity being audited
 * @param targetType The simple class name of the entity (e.g., "User", "Organization")
 * @param before     Snapshot of entity state before change (null for CREATE)
 * @param after      Snapshot of entity state after change (null for DELETE)
 * @param actorInfo  Information about the actor performing the action
 */
public record AuditSnapshot(
    String targetId,
    String targetType,
    Object before,
    Object after,
    ActorInfo actorInfo
) {
  public AuditSnapshot {
    Objects.requireNonNull(targetId, "targetId");
    Objects.requireNonNull(targetType, "targetType");
    Objects.requireNonNull(actorInfo, "actorInfo");
  }

  public static AuditSnapshot forCreate(String targetId, Object entity, ActorInfo actorInfo) {
    Objects.requireNonNull(entity, "entity");
    return new AuditSnapshot(targetId, entity.getClass().getSimpleName(), null, entity, actorInfo);
  }

  public static AuditSnapshot forUpdate(String targetId, Object before, Object after, ActorInfo actorInfo) {
    Objects.requireNonNull(before, "before");
    Objects.requireNonNull(after, "after");
    return new AuditSnapshot(targetId, after.getClass().getSimpleName(), before, after, actorInfo);
  }

  public static AuditSnapshot forUpdate(String targetId, Class<?> targetType, Object before, Object after, ActorInfo actorInfo) {
    Objects.requireNonNull(targetType, "targetType");
    return new AuditSnapshot(targetId, targetType.getSimpleName(), before, after, actorInfo);
  }

  public static AuditSnapshot forDelete(String targetId, Object entity, ActorInfo actorInfo) {
    Objects.requireNonNull(entity, "entity");
    return new AuditSnapshot(targetId, entity.getClass().getSimpleName(), entity, null, actorInfo);
  }
}
