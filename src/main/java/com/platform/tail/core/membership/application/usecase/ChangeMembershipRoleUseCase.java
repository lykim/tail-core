package com.platform.tail.core.membership.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.membership.application.command.ChangeMembershipRoleCommand;
import com.platform.tail.core.membership.application.result.ChangeMembershipRoleResult;
import com.platform.tail.core.membership.domain.Membership;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.membership.outport.MembershipRepository;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.audit.domain.AuditSnapshot;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.domain.ActorMembership;

import java.util.Objects;
import java.util.Optional;

public final class ChangeMembershipRoleUseCase
    extends AuthorizedUseCase<ChangeMembershipRoleCommand, ChangeMembershipRoleResult> {

  private final MembershipRepository membershipRepository;
  private final OrganizationRepository organizationRepository;
  private final PermissionChecker permissionChecker;

  public ChangeMembershipRoleUseCase(
      MembershipRepository membershipRepository,
      OrganizationRepository organizationRepository,
      PermissionChecker permissionChecker,
      AuditEventRepository auditEventRepository
  ) {
    super(auditEventRepository);
    this.membershipRepository = Objects.requireNonNull(membershipRepository, "membershipRepository");
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
  }

  @Override
  protected void authorize(ChangeMembershipRoleCommand command) {
    Membership targetMembership = membershipRepository.findById(command.membershipId())
        .orElseThrow(() -> new IllegalArgumentException("Membership not found: " + command.membershipId().value()));

    Organization targetOrg = organizationRepository.findById(targetMembership.organizationId())
        .orElseThrow(() -> new IllegalArgumentException("Organization not found"));

    boolean authorized = command.actor().memberships().stream()
        .anyMatch(m -> canChangeRole(m, targetOrg, command.targetRole()));

    if (!authorized) {
      throw new AccessDeniedException("Cannot change membership role");
    }
  }

  private boolean canChangeRole(ActorMembership actorMembership, Organization targetOrg, MembershipRole targetRole) {
    if (!permissionChecker.hasPermission(actorMembership, Permission.MEMBERSHIP_UPDATE)) {
      return false;
    }

    if (targetRole == MembershipRole.ADMIN && !permissionChecker.hasPermission(actorMembership, Permission.MEMBERSHIP_ASSIGN_ADMIN)) {
      return false;
    }

    if (targetRole == MembershipRole.OPERATOR && !permissionChecker.hasPermission(actorMembership, Permission.MEMBERSHIP_ASSIGN_OPERATOR)) {
      return false;
    }

    if (targetRole == MembershipRole.OWNER && actorMembership.role() != MembershipRole.OWNER) {
      return false;
    }

    if (actorMembership.organizationType() == OrganizationType.PLATFORM) {
      return true;
    }

    return organizationRepository.isEqualOrDescendant(actorMembership.organizationId(), targetOrg.id());
  }

  @Override
  protected ChangeMembershipRoleResult doExecute(ChangeMembershipRoleCommand command) {
    Membership existing = membershipRepository.findById(command.membershipId())
        .orElseThrow(() -> new IllegalArgumentException("Membership not found"));

    if (existing.role() == command.targetRole()) {
      return new ChangeMembershipRoleResult(
          existing.id(), existing.userId(), existing.organizationId(), existing.role(),
          existing, existing
      );
    }

    Membership updated = existing.withRole(command.targetRole());
    membershipRepository.save(updated);

    return new ChangeMembershipRoleResult(
        updated.id(), updated.userId(), updated.organizationId(), updated.role(),
        existing, updated
    );
  }

  @Override
  protected Optional<AuditSnapshot> captureAuditSnapshot(
      ChangeMembershipRoleCommand command,
      ChangeMembershipRoleResult result
  ) {
    return Optional.of(AuditSnapshot.forUpdate(
        result.membershipId().value().toString(),
        result.before(),
        result.after(),
        toActorInfo(command.actor())
    ));
  }
}
