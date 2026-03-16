package com.platform.tail.core.player.application.result;

import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.player.domain.PlayerId;
import com.platform.tail.core.player.domain.PlayerStatus;

import java.util.List;
import java.util.Objects;

public record ViewPlayersByOrganizationResult(
    List<PlayerSummary> players
) {
  public ViewPlayersByOrganizationResult {
    Objects.requireNonNull(players, "players");
  }

  public record PlayerSummary(
      PlayerId playerId,
      String username,
      String code,
      String displayName,
      OrganizationId registeredOrganizationId,
      PlayerStatus status
  ) {
    public PlayerSummary {
      Objects.requireNonNull(playerId, "playerId");
      Objects.requireNonNull(displayName, "displayName");
      Objects.requireNonNull(registeredOrganizationId, "registeredOrganizationId");
      Objects.requireNonNull(status, "status");
    }
  }
}
