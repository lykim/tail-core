package com.platform.tail.core.player.outport;

import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.player.domain.Player;
import com.platform.tail.core.player.domain.PlayerId;

import java.util.List;
import java.util.Optional;

public interface PlayerRepository {
  Optional<Player> findById(PlayerId id);

  List<Player> findByOrganizationId(OrganizationId organizationId);

  Player save(Player player);
}
