package com.platform.tail.core.organization.application.result;

import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.shared.query.PageResult;

import java.util.List;
import java.util.Objects;

public record ViewOrganizationsResult(
    PageResult<Organization> page,
    List<OrganizationType> allowedTypes
) {
  public ViewOrganizationsResult {
    Objects.requireNonNull(page, "page");
    Objects.requireNonNull(allowedTypes, "allowedTypes");
  }
}
