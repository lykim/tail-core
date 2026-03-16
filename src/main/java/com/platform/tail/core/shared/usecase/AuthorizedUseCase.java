package com.platform.tail.core.shared.usecase;

import java.util.Objects;

public abstract class AuthorizedUseCase<C, R> implements UseCase<C, R> {

  @Override
  public final R execute(C command) {
    Objects.requireNonNull(command, "command");
    authorize(command);
    return doExecute(command);
  }

  protected abstract void authorize(C command);

  protected abstract R doExecute(C command);
}
