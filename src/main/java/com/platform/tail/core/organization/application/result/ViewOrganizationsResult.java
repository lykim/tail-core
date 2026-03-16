package com.platform.tail.core.organization.application.result;

import com.platform.tail.core.organization.domain.Organization;

import java.util.List;
import java.util.Objects;

public record ViewOrganizationsResult(List<Organization> organizations) {
  public ViewOrganizationsResult {
    Objects.requireNonNull(organizations, "organizations");
  }
}
