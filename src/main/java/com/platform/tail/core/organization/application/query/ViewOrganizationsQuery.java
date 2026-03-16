package com.platform.tail.core.organization.application.query;

import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record ViewOrganizationsQuery(AuthenticatedUser actor) {
  public ViewOrganizationsQuery {
    Objects.requireNonNull(actor, "actor");
  }
}
