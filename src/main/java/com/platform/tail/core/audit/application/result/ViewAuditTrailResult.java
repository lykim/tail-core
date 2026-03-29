package com.platform.tail.core.audit.application.result;

import com.platform.tail.core.audit.domain.AuditEvent;
import com.platform.tail.core.shared.query.PageResult;

import java.util.Objects;

public record ViewAuditTrailResult(
    PageResult<AuditEvent> page
) {
  public ViewAuditTrailResult {
    Objects.requireNonNull(page, "page");
  }
}
