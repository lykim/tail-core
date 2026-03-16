package com.platform.tail.core.organization.application.exception;

public final class PlatformNotFoundException extends RuntimeException {
  public PlatformNotFoundException() {
    super("No platform organization found in the system");
  }
}
