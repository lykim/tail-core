package com.platform.tail.core.organization.application.result;

import com.platform.tail.core.organization.domain.Organization;

import java.util.Objects;

public record ViewOrganizationDetailResult(Organization organization) {
  public ViewOrganizationDetailResult {
    Objects.requireNonNull(organization, "organization");
  }
}
