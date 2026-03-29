package com.platform.tail.core.player.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.player.application.command.CreatePlayerCommand;
import com.platform.tail.core.player.application.result.CreatePlayerResult;
import com.platform.tail.core.player.domain.Player;
import com.platform.tail.core.player.domain.PlayerCode;
import com.platform.tail.core.player.domain.PlayerDisplayName;
import com.platform.tail.core.player.domain.PlayerId;
import com.platform.tail.core.player.domain.PlayerStatus;
import com.platform.tail.core.player.domain.PlayerUsername;
import com.platform.tail.core.player.outport.PlayerRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.shared.outport.UuidGenerator;
import com.platform.tail.core.audit.domain.AuditSnapshot;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.domain.ActorMembership;

import java.util.Objects;
import java.util.Optional;

public final class CreatePlayerUseCase
    extends AuthorizedUseCase<CreatePlayerCommand, CreatePlayerResult> {

  private final PlayerRepository playerRepository;
  private final OrganizationRepository organizationRepository;
  private final UuidGenerator uuidGenerator;
  private final PermissionChecker permissionChecker;

  public CreatePlayerUseCase(
      PlayerRepository playerRepository,
      OrganizationRepository organizationRepository,
      UuidGenerator uuidGenerator,
      PermissionChecker permissionChecker,
      AuditEventRepository auditEventRepository
  ) {
    super(auditEventRepository);
    this.playerRepository = Objects.requireNonNull(playerRepository, "playerRepository");
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.uuidGenerator = Objects.requireNonNull(uuidGenerator, "uuidGenerator");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
  }

  @Override
  protected void authorize(CreatePlayerCommand command) {
    OrganizationId targetOrgId = command.registeredOrganizationId();
    Organization targetOrg = organizationRepository.findById(targetOrgId)
        .orElseThrow(() -> new IllegalArgumentException("Organization not found: " + targetOrgId.value()));

    boolean authorized = command.actor().memberships().stream()
        .anyMatch(m -> canCreatePlayer(m, targetOrg));

    if (!authorized) {
      throw new AccessDeniedException("Cannot create player in organization: " + targetOrgId.value());
    }
  }

  private boolean canCreatePlayer(ActorMembership actorMembership, Organization targetOrg) {
    if (!permissionChecker.hasPermission(actorMembership, Permission.PLAYER_CREATE)) {
      return false;
    }

    if (actorMembership.organizationType() == OrganizationType.PLATFORM) {
      return true;
    }

    return organizationRepository.isEqualOrDescendant(actorMembership.organizationId(), targetOrg.id());
  }

  @Override
  protected CreatePlayerResult doExecute(CreatePlayerCommand command) {
    if (command.parentAgentOrganizationId() != null) {
      Organization parentAgent = organizationRepository.findById(command.parentAgentOrganizationId())
          .orElseThrow(() -> new IllegalArgumentException("Parent agent organization not found"));
      if (parentAgent.type() != OrganizationType.AGENT) {
        throw new IllegalArgumentException("Parent organization must be of type AGENT");
      }
    }

    PlayerId playerId = PlayerId.of(uuidGenerator.generate());
    PlayerUsername username = command.username() != null && !command.username().isBlank()
        ? PlayerUsername.of(command.username()) : null;
    PlayerCode code = command.code() != null && !command.code().isBlank()
        ? PlayerCode.of(command.code()) : null;

    Player player = new Player(
        playerId,
        username,
        code,
        PlayerDisplayName.of(command.displayName()),
        command.registeredOrganizationId(),
        command.parentAgentOrganizationId(),
        PlayerStatus.ACTIVE
    );

    playerRepository.save(player);

    return new CreatePlayerResult(
        playerId,
        username != null ? username.value() : null,
        code != null ? code.value() : null,
        command.displayName(),
        command.registeredOrganizationId(),
        command.parentAgentOrganizationId(),
        PlayerStatus.ACTIVE,
        player
    );
  }

  @Override
  protected Optional<AuditSnapshot> captureAuditSnapshot(
      CreatePlayerCommand command,
      CreatePlayerResult result
  ) {
    return Optional.of(AuditSnapshot.forCreate(
        result.playerId().value().toString(),
        result.player(),
        toActorInfo(command.actor())
    ));
  }
}
