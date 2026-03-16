package com.platform.tail.core.user.outport;

import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Optional;

public interface JwtTokenService {
  String issue(AuthenticatedUser user);

  Optional<AuthenticatedUser> verify(String token);
}
