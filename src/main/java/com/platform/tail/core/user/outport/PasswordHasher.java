package com.platform.tail.core.user.outport;

import com.platform.tail.core.user.domain.PasswordHash;

public interface PasswordHasher {
  PasswordHash hash(String plainPassword);

  boolean matches(String plainPassword, PasswordHash passwordHash);
}
