package com.platform.tail.core.organization.application.result;

import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.shared.query.PageResult;

import java.util.Objects;

public record ViewOrganizationsResult(PageResult<Organization> page) {
  public ViewOrganizationsResult {
    Objects.requireNonNull(page, "page");
  }
}
