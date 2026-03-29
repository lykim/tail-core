package com.platform.tail.core.shared.test;

import com.platform.tail.core.audit.application.query.AuditTrailFilter;
import com.platform.tail.core.audit.application.query.AuditTrailSortField;
import com.platform.tail.core.audit.domain.AuditEvent;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.query.PageRequest;
import com.platform.tail.core.shared.query.PageResult;
import com.platform.tail.core.shared.query.SortDirection;

import java.util.List;
import java.util.Set;

public final class NoOpAuditEventRepository implements AuditEventRepository {

  @Override
  public void save(AuditEvent event) {
  }

  @Override
  public PageResult<AuditEvent> findAll(
      PageRequest pageRequest,
      AuditTrailFilter filter,
      AuditTrailSortField sortBy,
      SortDirection sortDir,
      Set<String> allowedOrganizationIds
  ) {
    return PageResult.of(List.of(), pageRequest, 0);
  }
}
