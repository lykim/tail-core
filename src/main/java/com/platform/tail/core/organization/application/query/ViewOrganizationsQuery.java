package com.platform.tail.core.organization.application.query;

import com.platform.tail.core.shared.query.PageRequest;
import com.platform.tail.core.shared.query.SortDirection;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record ViewOrganizationsQuery(
    AuthenticatedUser actor,
    PageRequest pageRequest,
    OrganizationFilter filter,
    OrganizationSortField sortBy,
    SortDirection sortDir
) {
  public ViewOrganizationsQuery {
    Objects.requireNonNull(actor, "actor");
    if (pageRequest == null) {
      pageRequest = PageRequest.defaultPage();
    }
    if (filter == null) {
      filter = OrganizationFilter.empty();
    }
    if (sortBy == null) {
      sortBy = OrganizationSortField.NAME;
    }
    if (sortDir == null) {
      sortDir = SortDirection.ASC;
    }
  }

  public static ViewOrganizationsQuery of(AuthenticatedUser actor) {
    return new ViewOrganizationsQuery(actor, null, null, null, null);
  }
}
