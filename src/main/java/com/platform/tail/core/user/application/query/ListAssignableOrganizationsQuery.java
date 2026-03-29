package com.platform.tail.core.user.application.query;

import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.shared.query.PageRequest;
import com.platform.tail.core.shared.query.SortDirection;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record ListAssignableOrganizationsQuery(
    AuthenticatedUser actor,
    PageRequest pageRequest,
    String search,
    OrganizationType type,
    AssignableOrgSortField sortBy,
    SortDirection sortDir
) {
  public ListAssignableOrganizationsQuery {
    Objects.requireNonNull(actor, "actor");
    Objects.requireNonNull(pageRequest, "pageRequest");
    Objects.requireNonNull(sortBy, "sortBy");
    Objects.requireNonNull(sortDir, "sortDir");
  }

  public static ListAssignableOrganizationsQuery of(AuthenticatedUser actor) {
    return new ListAssignableOrganizationsQuery(
        actor,
        PageRequest.of(null, null),
        null,
        null,
        AssignableOrgSortField.NAME,
        SortDirection.ASC
    );
  }

  public enum AssignableOrgSortField {
    NAME, CODE, TYPE;

    public static AssignableOrgSortField fromString(String value) {
      if (value == null || value.isBlank()) {
        return NAME;
      }
      try {
        return valueOf(value.toUpperCase());
      } catch (IllegalArgumentException e) {
        return NAME;
      }
    }
  }
}
