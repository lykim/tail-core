package com.platform.tail.core.shared.usecase;

public interface UseCase<C, R> {
  R execute(C command);
}
