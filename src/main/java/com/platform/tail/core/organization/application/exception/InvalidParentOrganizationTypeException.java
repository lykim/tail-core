package com.platform.tail.core.organization.application.exception;

import com.platform.tail.core.organization.domain.OrganizationType;

import java.util.Objects;

public final class InvalidParentOrganizationTypeException extends RuntimeException {
  public InvalidParentOrganizationTypeException(OrganizationType expected, OrganizationType actual) {
    super("Invalid parent organization type. Expected: "
        + Objects.requireNonNull(expected, "expected")
        + ", actual: "
        + Objects.requireNonNull(actual, "actual"));
  }
}
