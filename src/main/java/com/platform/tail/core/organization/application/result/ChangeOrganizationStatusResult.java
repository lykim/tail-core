package com.platform.tail.core.organization.application.result;

import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationStatus;

import java.util.Objects;

public record ChangeOrganizationStatusResult(
    OrganizationId organizationId,
    OrganizationStatus status,
    Organization before,
    Organization after
) {
  public ChangeOrganizationStatusResult {
    Objects.requireNonNull(organizationId, "organizationId");
    Objects.requireNonNull(status, "status");
    Objects.requireNonNull(before, "before");
    Objects.requireNonNull(after, "after");
  }
}
