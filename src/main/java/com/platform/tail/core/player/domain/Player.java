package com.platform.tail.core.player.domain;

import com.platform.tail.core.organization.domain.OrganizationId;

import java.util.Objects;

public final class Player {
  private final PlayerId id;
  private final PlayerUsername username;
  private final PlayerCode code;
  private final PlayerDisplayName displayName;
  private final OrganizationId registeredOrganizationId;
  private final OrganizationId parentAgentOrganizationId;
  private final PlayerStatus status;

  public Player(
      PlayerId id,
      PlayerUsername username,
      PlayerCode code,
      PlayerDisplayName displayName,
      OrganizationId registeredOrganizationId,
      OrganizationId parentAgentOrganizationId,
      PlayerStatus status
  ) {
    this.id = Objects.requireNonNull(id, "id");
    this.username = username;
    this.code = code;
    this.displayName = Objects.requireNonNull(displayName, "displayName");
    this.registeredOrganizationId = Objects.requireNonNull(registeredOrganizationId, "registeredOrganizationId");
    this.parentAgentOrganizationId = parentAgentOrganizationId;
    this.status = Objects.requireNonNull(status, "status");

    if (username == null && code == null) {
      throw new IllegalArgumentException("Either username or code must be provided");
    }
  }

  public PlayerId id() {
    return id;
  }

  public PlayerUsername username() {
    return username;
  }

  public PlayerCode code() {
    return code;
  }

  public PlayerDisplayName displayName() {
    return displayName;
  }

  public OrganizationId registeredOrganizationId() {
    return registeredOrganizationId;
  }

  public OrganizationId parentAgentOrganizationId() {
    return parentAgentOrganizationId;
  }

  public PlayerStatus status() {
    return status;
  }

  @Override
  public boolean equals(Object o) {
    return o instanceof Player that && id.equals(that.id);
  }

  @Override
  public int hashCode() {
    return id.hashCode();
  }
}
