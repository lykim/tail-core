package com.platform.tail.core.player.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.player.application.command.ChangePlayerStatusCommand;
import com.platform.tail.core.player.application.result.ChangePlayerStatusResult;
import com.platform.tail.core.player.domain.Player;
import com.platform.tail.core.player.domain.PlayerStatus;
import com.platform.tail.core.player.outport.PlayerRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.audit.domain.AuditSnapshot;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.domain.ActorMembership;

import java.util.Objects;
import java.util.Optional;

public final class ChangePlayerStatusUseCase
    extends AuthorizedUseCase<ChangePlayerStatusCommand, ChangePlayerStatusResult> {

  private final PlayerRepository playerRepository;
  private final OrganizationRepository organizationRepository;
  private final PermissionChecker permissionChecker;

  public ChangePlayerStatusUseCase(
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
  protected void authorize(ChangePlayerStatusCommand command) {
    Player player = playerRepository.findById(command.playerId())
        .orElseThrow(() -> new IllegalArgumentException("Player not found: " + command.playerId().value()));

    Organization targetOrg = organizationRepository.findById(player.registeredOrganizationId())
        .orElseThrow(() -> new IllegalArgumentException("Organization not found"));

    boolean authorized = command.actor().memberships().stream()
        .anyMatch(m -> canChangeStatus(m, targetOrg, command.targetStatus()));

    if (!authorized) {
      throw new AccessDeniedException("Cannot change player status");
    }
  }

  private boolean canChangeStatus(ActorMembership actorMembership, Organization targetOrg, PlayerStatus targetStatus) {
    Permission requiredPermission = targetStatus == PlayerStatus.ACTIVE
        ? Permission.PLAYER_ACTIVATE : Permission.PLAYER_DEACTIVATE;

    if (!permissionChecker.hasPermission(actorMembership, requiredPermission)) {
      return false;
    }

    if (actorMembership.organizationType() == OrganizationType.PLATFORM) {
      return true;
    }

    return organizationRepository.isEqualOrDescendant(actorMembership.organizationId(), targetOrg.id());
  }

  @Override
  protected ChangePlayerStatusResult doExecute(ChangePlayerStatusCommand command) {
    Player existing = playerRepository.findById(command.playerId())
        .orElseThrow(() -> new IllegalArgumentException("Player not found"));

    Player updated = new Player(
        existing.id(),
        existing.username(),
        existing.code(),
        existing.displayName(),
        existing.registeredOrganizationId(),
        existing.parentAgentOrganizationId(),
        command.targetStatus()
    );

    playerRepository.save(updated);

    return new ChangePlayerStatusResult(
        updated.id(),
        updated.displayName().value(),
        updated.status(),
        existing,
        updated
    );
  }

  @Override
  protected Optional<AuditSnapshot> captureAuditSnapshot(
      ChangePlayerStatusCommand command,
      ChangePlayerStatusResult result
  ) {
    return Optional.of(AuditSnapshot.forUpdate(
        result.playerId().value().toString(),
        result.before(),
        result.after(),
        toActorInfo(command.actor())
    ));
  }
}
