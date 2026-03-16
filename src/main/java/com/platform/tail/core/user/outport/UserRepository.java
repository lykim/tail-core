package com.platform.tail.core.user.outport;

import com.platform.tail.core.user.domain.User;
import com.platform.tail.core.user.domain.Username;

import java.util.Optional;

public interface UserRepository {
  Optional<User> findByUsername(Username username);
}
