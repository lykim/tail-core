package com.platform.tail.core.player.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.player.application.command.UpdatePlayerOperationalDataCommand;
import com.platform.tail.core.player.application.result.UpdatePlayerOperationalDataResult;
import com.platform.tail.core.player.domain.Player;
import com.platform.tail.core.player.domain.PlayerDisplayName;
import com.platform.tail.core.player.outport.PlayerRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.audit.domain.AuditSnapshot;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.domain.ActorMembership;

import java.util.Objects;
import java.util.Optional;

public final class UpdatePlayerOperationalDataUseCase
    extends AuthorizedUseCase<UpdatePlayerOperationalDataCommand, UpdatePlayerOperationalDataResult> {

  private final PlayerRepository playerRepository;
  private final OrganizationRepository organizationRepository;
  private final PermissionChecker permissionChecker;

  public UpdatePlayerOperationalDataUseCase(
      PlayerRepository playerRepository,
      OrganizationRepository organizationRepository,
      PermissionChecker permissionChecker,
      AuditEventRepository auditEventRepository
  ) {
    super(auditEventRepository);
    this.playerRepository = Objects.requireNonNull(playerRepository, "playerRepository");
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
  }

  @Override
  protected void authorize(UpdatePlayerOperationalDataCommand command) {
    Player player = playerRepository.findById(command.playerId())
        .orElseThrow(() -> new IllegalArgumentException("Player not found: " + command.playerId().value()));

    Organization targetOrg = organizationRepository.findById(player.registeredOrganizationId())
        .orElseThrow(() -> new IllegalArgumentException("Organization not found"));

    boolean authorized = command.actor().memberships().stream()
        .anyMatch(m -> canUpdatePlayer(m, targetOrg));

    if (!authorized) {
      throw new AccessDeniedException("Cannot update player operational data");
    }
  }

  private boolean canUpdatePlayer(ActorMembership actorMembership, Organization targetOrg) {
    if (!permissionChecker.hasPermission(actorMembership, Permission.PLAYER_UPDATE)) {
      return false;
    }

    if (actorMembership.organizationType() == OrganizationType.PLATFORM) {
      return true;
    }

    return organizationRepository.isEqualOrDescendant(actorMembership.organizationId(), targetOrg.id());
  }

  @Override
  protected UpdatePlayerOperationalDataResult doExecute(UpdatePlayerOperationalDataCommand command) {
    Player existing = playerRepository.findById(command.playerId())
        .orElseThrow(() -> new IllegalArgumentException("Player not found"));

    PlayerDisplayName displayName = command.displayName() != null && !command.displayName().isBlank()
        ? PlayerDisplayName.of(command.displayName())
        : existing.displayName();

    Player updated = new Player(
        existing.id(),
        existing.username(),
        existing.code(),
        displayName,
        existing.registeredOrganizationId(),
        existing.parentAgentOrganizationId(),
        existing.status()
    );

    playerRepository.save(updated);

    return new UpdatePlayerOperationalDataResult(
        updated.id(),
        updated.username() != null ? updated.username().value() : null,
        updated.code() != null ? updated.code().value() : null,
        updated.displayName().value(),
        updated.status(),
        existing,
        updated
    );
  }

  @Override
  protected Optional<AuditSnapshot> captureAuditSnapshot(
      UpdatePlayerOperationalDataCommand command,
      UpdatePlayerOperationalDataResult result
  ) {
    return Optional.of(AuditSnapshot.forUpdate(
        result.playerId().value().toString(),
        result.before(),
        result.after(),
        toActorInfo(command.actor())
    ));
  }
}
