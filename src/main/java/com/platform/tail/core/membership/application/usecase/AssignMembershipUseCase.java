package com.platform.tail.core.membership.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.membership.application.command.AssignMembershipCommand;
import com.platform.tail.core.membership.application.result.AssignMembershipResult;
import com.platform.tail.core.membership.domain.Membership;
import com.platform.tail.core.membership.domain.MembershipId;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.membership.outport.MembershipRepository;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.shared.outport.UuidGenerator;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.domain.ActorMembership;
import com.platform.tail.core.user.domain.UserId;

import java.util.Objects;
import java.util.Set;

public final class AssignMembershipUseCase
    extends AuthorizedUseCase<AssignMembershipCommand, AssignMembershipResult> {

  private final MembershipRepository membershipRepository;
  private final OrganizationRepository organizationRepository;
  private final UuidGenerator uuidGenerator;
  private final RolePermissionProvider rolePermissionProvider;

  public AssignMembershipUseCase(
      MembershipRepository membershipRepository,
      OrganizationRepository organizationRepository,
      UuidGenerator uuidGenerator,
      RolePermissionProvider rolePermissionProvider
  ) {
    this.membershipRepository = Objects.requireNonNull(membershipRepository, "membershipRepository");
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.uuidGenerator = Objects.requireNonNull(uuidGenerator, "uuidGenerator");
    this.rolePermissionProvider = Objects.requireNonNull(rolePermissionProvider, "rolePermissionProvider");
  }

  @Override
  protected void authorize(AssignMembershipCommand command) {
    OrganizationId targetOrgId = command.targetOrganizationId();
    Organization targetOrg = organizationRepository.findById(targetOrgId)
        .orElseThrow(() -> new IllegalArgumentException("Target organization not found: " + targetOrgId.value()));

    boolean authorized = command.actor().memberships().stream()
        .anyMatch(m -> canAssignMembership(m, targetOrg, command.role()));

    if (!authorized) {
      throw new AccessDeniedException("Cannot assign membership to organization: " + targetOrgId.value());
    }
  }

  private boolean canAssignMembership(ActorMembership actorMembership, Organization targetOrg, MembershipRole targetRole) {
    Set<Permission> permissions = rolePermissionProvider.getPermissions(
        actorMembership.role(), actorMembership.organizationType()
    );

    if (!permissions.contains(Permission.MEMBERSHIP_CREATE)) {
      return false;
    }

    if (targetRole == MembershipRole.ADMIN && !permissions.contains(Permission.MEMBERSHIP_ASSIGN_ADMIN)) {
      return false;
    }

    if (targetRole == MembershipRole.OPERATOR && !permissions.contains(Permission.MEMBERSHIP_ASSIGN_OPERATOR)) {
      return false;
    }

    if (actorMembership.organizationType() == OrganizationType.PLATFORM) {
      return true;
    }

    OrganizationId actorOrgId = actorMembership.organizationId();
    return organizationRepository.isEqualOrDescendant(actorOrgId, targetOrg.id());
  }

  @Override
  protected AssignMembershipResult doExecute(AssignMembershipCommand command) {
    UserId targetUserId = command.targetUserId();
    OrganizationId targetOrgId = command.targetOrganizationId();

    if (membershipRepository.existsByUserIdAndOrganizationId(targetUserId, targetOrgId)) {
      throw new IllegalArgumentException("User already has membership in this organization");
    }

    MembershipId membershipId = MembershipId.of(uuidGenerator.generate());
    Membership membership = new Membership(
        membershipId,
        targetUserId,
        targetOrgId,
        command.role(),
        command.status()
    );

    membershipRepository.save(membership);

    return new AssignMembershipResult(
        membershipId,
        targetUserId,
        targetOrgId,
        command.role(),
        command.status()
    );
  }
}
