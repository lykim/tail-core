package com.platform.tail.core.organization.application.command;

import com.platform.tail.core.organization.domain.OrganizationCode;
import com.platform.tail.core.organization.domain.OrganizationName;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record CreateMerchantOrganizationCommand(
    OrganizationName name,
    OrganizationCode code,
    AuthenticatedUser actor
) {
  public CreateMerchantOrganizationCommand {
    Objects.requireNonNull(name, "name");
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(actor, "actor");
  }
}
