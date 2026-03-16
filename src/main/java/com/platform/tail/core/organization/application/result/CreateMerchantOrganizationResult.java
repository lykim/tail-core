package com.platform.tail.core.organization.application.result;

import com.platform.tail.core.organization.domain.OrganizationId;

import java.util.Objects;

public record CreateMerchantOrganizationResult(OrganizationId organizationId) {
  public CreateMerchantOrganizationResult {
    Objects.requireNonNull(organizationId, "organizationId");
  }
}
