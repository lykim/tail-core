package com.platform.tail.core.player.application.result;

import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.player.domain.Player;
import com.platform.tail.core.player.domain.PlayerId;
import com.platform.tail.core.player.domain.PlayerStatus;

import java.util.Objects;

public record CreatePlayerResult(
    PlayerId playerId,
    String username,
    String code,
    String displayName,
    OrganizationId registeredOrganizationId,
    OrganizationId parentAgentOrganizationId,
    PlayerStatus status,
    Player player
) {
  public CreatePlayerResult {
    Objects.requireNonNull(playerId, "playerId");
    Objects.requireNonNull(displayName, "displayName");
    Objects.requireNonNull(registeredOrganizationId, "registeredOrganizationId");
    Objects.requireNonNull(status, "status");
    Objects.requireNonNull(player, "player");
  }
}
