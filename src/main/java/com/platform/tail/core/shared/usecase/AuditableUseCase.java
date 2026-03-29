package com.platform.tail.core.shared.usecase;

import com.platform.tail.core.audit.domain.AuditEvent;
import com.platform.tail.core.audit.domain.AuditSnapshot;
import com.platform.tail.core.audit.outport.AuditEventRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Base class for use cases that support audit trail.
 * Provides template method pattern for executing use cases with audit logging.
 *
 * @param <C> Command type
 * @param <R> Result type
 */
public abstract class AuditableUseCase<C, R> implements UseCase<C, R> {

  private final AuditEventRepository auditEventRepository;

  protected AuditableUseCase(AuditEventRepository auditEventRepository) {
    this.auditEventRepository = Objects.requireNonNull(auditEventRepository, "auditEventRepository");
  }

  @Override
  public final R execute(C command) {
    Objects.requireNonNull(command, "command");
    beforeExecute(command);
    R result = doExecute(command);
    captureAuditSnapshot(command, result)
        .map(this::buildAuditEvent)
        .ifPresent(auditEventRepository::save);
    return result;
  }

  /**
   * Hook method called before doExecute.
   * Subclasses can override to add pre-execution logic (e.g., authorization).
   */
  protected void beforeExecute(C command) {
    // default: no-op
  }

  /**
   * Executes the use case logic.
   */
  protected abstract R doExecute(C command);

  /**
   * Captures audit snapshot data from the entity being created/updated/deleted.
   * Override this method to provide entity snapshots for audit trail.
   *
   * @param command the command that was executed
   * @param result  the result of the execution
   * @return Optional containing AuditSnapshot, or empty if no audit is needed
   */
  protected Optional<AuditSnapshot> captureAuditSnapshot(C command, R result) {
    return Optional.empty();
  }

  /**
   * Builds an AuditEvent from the captured snapshot.
   * Subclasses can override to customize the event creation.
   */
  protected AuditEvent buildAuditEvent(AuditSnapshot snapshot) {
    String action = determineAction(snapshot);
    return new AuditEvent(
        snapshot.actorInfo(),
        action,
        snapshot.targetType(),
        snapshot.targetId(),
        snapshot.before(),
        snapshot.after(),
        Instant.now()
    );
  }

  private String determineAction(AuditSnapshot snapshot) {
    if (snapshot.before() == null && snapshot.after() != null) {
      return "CREATED";
    } else if (snapshot.before() != null && snapshot.after() == null) {
      return "DELETED";
    } else {
      return "UPDATED";
    }
  }
}
