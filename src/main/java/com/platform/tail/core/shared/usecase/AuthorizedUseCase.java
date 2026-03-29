package com.platform.tail.core.shared.usecase;

import com.platform.tail.core.audit.domain.ActorInfo;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.user.domain.AuthenticatedUser;

/**
 * Base class for use cases that require authorization.
 * Extends AuditableUseCase to support audit trail.
 *
 * @param <C> Command type
 * @param <R> Result type
 */
public abstract class AuthorizedUseCase<C, R> extends AuditableUseCase<C, R> {

  protected AuthorizedUseCase(AuditEventRepository auditEventRepository) {
    super(auditEventRepository);
  }

  @Override
  protected void beforeExecute(C command) {
    authorize(command);
  }

  protected abstract void authorize(C command);

  protected ActorInfo toActorInfo(AuthenticatedUser actor) {
    var membership = actor.memberships().isEmpty() ? null : actor.memberships().getFirst();
    return new ActorInfo(
        actor.userId().value().toString(),
        actor.username().value(),
        membership != null ? membership.organizationType().name() : null,
        membership != null ? membership.organizationId().value().toString() : null,
        membership != null ? membership.role().name() : null
    );
  }
}
