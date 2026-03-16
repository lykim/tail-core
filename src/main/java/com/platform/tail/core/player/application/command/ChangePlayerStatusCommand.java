package com.platform.tail.core.player.application.command;

import com.platform.tail.core.player.domain.PlayerId;
import com.platform.tail.core.player.domain.PlayerStatus;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record ChangePlayerStatusCommand(
    PlayerId playerId,
    PlayerStatus targetStatus,
    AuthenticatedUser actor
) {
  public ChangePlayerStatusCommand {
    Objects.requireNonNull(playerId, "playerId");
    Objects.requireNonNull(targetStatus, "targetStatus");
    Objects.requireNonNull(actor, "actor");
  }
}
