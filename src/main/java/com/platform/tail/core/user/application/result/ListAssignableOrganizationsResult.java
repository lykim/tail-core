package com.platform.tail.core.user.application.result;

import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.shared.query.PageResult;

import java.util.List;
import java.util.Objects;

public record ListAssignableOrganizationsResult(
    PageResult<AssignableOrganization> page,
    List<OrganizationType> allowedTypes
) {
  public ListAssignableOrganizationsResult {
    Objects.requireNonNull(page, "page");
    Objects.requireNonNull(allowedTypes, "allowedTypes");
  }

  public record AssignableOrganization(
      String id,
      String name,
      String code,
      OrganizationType type,
      String parentName
  ) {
    public AssignableOrganization {
      Objects.requireNonNull(id, "id");
      Objects.requireNonNull(name, "name");
      Objects.requireNonNull(code, "code");
      Objects.requireNonNull(type, "type");
    }
  }
}
