package com.platform.tail.core.audit.application.query;

import com.platform.tail.core.shared.query.PageRequest;
import com.platform.tail.core.shared.query.SortDirection;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record ViewAuditTrailQuery(
    AuthenticatedUser actor,
    PageRequest pageRequest,
    AuditTrailFilter filter,
    AuditTrailSortField sortBy,
    SortDirection sortDir
) {
  public ViewAuditTrailQuery {
    Objects.requireNonNull(actor, "actor");
    if (pageRequest == null) {
      pageRequest = PageRequest.defaultPage();
    }
    if (filter == null) {
      filter = AuditTrailFilter.empty();
    }
    if (sortBy == null) {
      sortBy = AuditTrailSortField.TIMESTAMP;
    }
    if (sortDir == null) {
      sortDir = SortDirection.DESC;
    }
  }

  public static ViewAuditTrailQuery of(AuthenticatedUser actor) {
    return new ViewAuditTrailQuery(actor, null, null, null, null);
  }
}
