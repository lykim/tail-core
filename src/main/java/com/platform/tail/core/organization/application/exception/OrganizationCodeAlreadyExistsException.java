package com.platform.tail.core.organization.application.exception;

import java.util.Objects;

public final class OrganizationCodeAlreadyExistsException extends RuntimeException {
  public OrganizationCodeAlreadyExistsException(String code) {
    super("Organization code already exists: " + Objects.requireNonNull(code, "code"));
  }
}
