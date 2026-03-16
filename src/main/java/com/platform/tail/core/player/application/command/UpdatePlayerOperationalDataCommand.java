package com.platform.tail.core.player.application.command;

import com.platform.tail.core.player.domain.PlayerId;
import com.platform.tail.core.user.domain.AuthenticatedUser;

import java.util.Objects;

public record UpdatePlayerOperationalDataCommand(
    PlayerId playerId,
    String displayName,
    AuthenticatedUser actor
) {
  public UpdatePlayerOperationalDataCommand {
    Objects.requireNonNull(playerId, "playerId");
    Objects.requireNonNull(actor, "actor");
  }
}
