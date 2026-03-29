package com.platform.tail.core.player.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.player.application.query.ViewPlayersByOrganizationQuery;
import com.platform.tail.core.player.application.result.ViewPlayersByOrganizationResult;
import com.platform.tail.core.player.domain.Player;
import com.platform.tail.core.player.outport.PlayerRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.domain.ActorMembership;

import java.util.List;
import java.util.Objects;

public final class ViewPlayersByOrganizationUseCase
    extends AuthorizedUseCase<ViewPlayersByOrganizationQuery, ViewPlayersByOrganizationResult> {

  private final PlayerRepository playerRepository;
  private final OrganizationRepository organizationRepository;
  private final PermissionChecker permissionChecker;

  public ViewPlayersByOrganizationUseCase(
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
  protected void authorize(ViewPlayersByOrganizationQuery query) {
    OrganizationId targetOrgId = query.organizationId();
    Organization targetOrg = organizationRepository.findById(targetOrgId)
        .orElseThrow(() -> new IllegalArgumentException("Organization not found: " + targetOrgId.value()));

    boolean authorized = query.actor().memberships().stream()
        .anyMatch(m -> canViewPlayers(m, targetOrg));

    if (!authorized) {
      throw new AccessDeniedException("Cannot view players in organization: " + targetOrgId.value());
    }
  }

  private boolean canViewPlayers(ActorMembership actorMembership, Organization targetOrg) {
    if (!permissionChecker.hasPermission(actorMembership, Permission.PLAYER_VIEW)) {
      return false;
    }

    if (actorMembership.organizationType() == OrganizationType.PLATFORM) {
      return true;
    }

    return organizationRepository.isEqualOrDescendant(actorMembership.organizationId(), targetOrg.id());
  }

  @Override
  protected ViewPlayersByOrganizationResult doExecute(ViewPlayersByOrganizationQuery query) {
    List<Player> players = playerRepository.findByOrganizationId(query.organizationId());

    List<ViewPlayersByOrganizationResult.PlayerSummary> summaries = players.stream()
        .map(p -> new ViewPlayersByOrganizationResult.PlayerSummary(
            p.id(),
            p.username() != null ? p.username().value() : null,
            p.code() != null ? p.code().value() : null,
            p.displayName().value(),
            p.registeredOrganizationId(),
            p.status()
        ))
        .toList();

    return new ViewPlayersByOrganizationResult(summaries);
  }
}
