package com.platform.tail.core.audit.outport;

import com.platform.tail.core.audit.domain.AuditEvent;
import com.platform.tail.core.audit.application.query.AuditTrailFilter;
import com.platform.tail.core.audit.application.query.AuditTrailSortField;
import com.platform.tail.core.shared.query.PageRequest;
import com.platform.tail.core.shared.query.PageResult;
import com.platform.tail.core.shared.query.SortDirection;

import java.util.Set;

public interface AuditEventRepository {

  void save(AuditEvent event);

  PageResult<AuditEvent> findAll(
      PageRequest pageRequest,
      AuditTrailFilter filter,
      AuditTrailSortField sortBy,
      SortDirection sortDir,
      Set<String> allowedOrganizationIds
  );
}
