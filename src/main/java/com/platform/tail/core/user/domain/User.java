package com.platform.tail.core.user.domain;

import java.util.Objects;

public final class User {
  private final UserId id;
  private final Username username;
  private final PasswordHash passwordHash;
  private final UserStatus status;

  public User(UserId id, Username username, PasswordHash passwordHash, UserStatus status) {
    this.id = Objects.requireNonNull(id, "id");
    this.username = Objects.requireNonNull(username, "username");
    this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
    this.status = Objects.requireNonNull(status, "status");
  }

  public UserId id() {
    return id;
  }

  public Username username() {
    return username;
  }

  public PasswordHash passwordHash() {
    return passwordHash;
  }

  public UserStatus status() {
    return status;
  }

  @Override
  public boolean equals(Object o) {
    return o instanceof User that && id.equals(that.id);
  }

  @Override
  public int hashCode() {
    return id.hashCode();
  }
}
