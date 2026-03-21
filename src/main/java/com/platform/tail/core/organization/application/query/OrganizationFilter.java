package com.platform.tail.core.organization.application.query;

import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationStatus;
import com.platform.tail.core.organization.domain.OrganizationType;

public record OrganizationFilter(
    String search,
    OrganizationType type,
    OrganizationStatus status,
    OrganizationId parentId
) {
  public static OrganizationFilter empty() {
    return new OrganizationFilter(null, null, null, null);
  }

  public boolean hasSearch() {
    return search != null && !search.isBlank();
  }

  public boolean hasType() {
    return type != null;
  }

  public boolean hasStatus() {
    return status != null;
  }

  public boolean hasParentId() {
    return parentId != null;
  }
}
