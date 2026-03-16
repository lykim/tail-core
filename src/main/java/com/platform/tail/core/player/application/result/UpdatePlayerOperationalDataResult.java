package com.platform.tail.core.player.application.result;

import com.platform.tail.core.player.domain.PlayerId;
import com.platform.tail.core.player.domain.PlayerStatus;

import java.util.Objects;

public record UpdatePlayerOperationalDataResult(
    PlayerId playerId,
    String username,
    String code,
    String displayName,
    PlayerStatus status
) {
  public UpdatePlayerOperationalDataResult {
    Objects.requireNonNull(playerId, "playerId");
    Objects.requireNonNull(displayName, "displayName");
    Objects.requireNonNull(status, "status");
  }
}
