package com.platform.tail.core.accesscontrol.domain;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public enum Permission {
  ORGANIZATION_VIEW("organization.view"),
  ORGANIZATION_CREATE("organization.create"),
  ORGANIZATION_UPDATE("organization.update"),
  ORGANIZATION_ACTIVATE("organization.activate"),
  ORGANIZATION_DEACTIVATE("organization.deactivate"),
  MEMBERSHIP_VIEW("membership.view"),
  MEMBERSHIP_CREATE("membership.create"),
  MEMBERSHIP_UPDATE("membership.update"),
  MEMBERSHIP_REMOVE("membership.remove"),
  MEMBERSHIP_ASSIGN_ADMIN("membership.assign_admin"),
  MEMBERSHIP_ASSIGN_OPERATOR("membership.assign_operator"),
  USER_VIEW("user.view"),
  USER_CREATE("user.create"),
  USER_UPDATE("user.update"),
  PLAYER_VIEW("player.view"),
  PLAYER_CREATE("player.create"),
  PLAYER_UPDATE("player.update"),
  PLAYER_ACTIVATE("player.activate"),
  PLAYER_DEACTIVATE("player.deactivate"),
  AUDIT_VIEW("audit.view");

  private static final Map<String, Permission> BY_VALUE;

  static {
    Map<String, Permission> map = new HashMap<>();
    for (Permission p : values()) {
      map.put(p.value, p);
    }
    BY_VALUE = Collections.unmodifiableMap(map);
  }

  private final String value;

  Permission(String value) {
    this.value = value;
  }

  public String value() {
    return value;
  }

  public static Permission fromValue(String value) {
    Permission permission = BY_VALUE.get(value);
    if (permission == null) {
      throw new IllegalArgumentException("Unknown permission: " + value);
    }
    return permission;
  }
}
