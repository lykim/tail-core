package com.platform.tail.core.membership.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.membership.application.command.AssignMembershipCommand;
import com.platform.tail.core.membership.application.result.AssignMembershipResult;
import com.platform.tail.core.membership.domain.Membership;
import com.platform.tail.core.membership.domain.MembershipId;
import com.platform.tail.core.membership.outport.MembershipRepository;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.shared.outport.UuidGenerator;
import com.platform.tail.core.audit.domain.AuditSnapshot;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.domain.UserId;

import java.util.Objects;
import java.util.Optional;

public final class AssignMembershipUseCase
    extends AuthorizedUseCase<AssignMembershipCommand, AssignMembershipResult> {

  private final MembershipRepository membershipRepository;
  private final OrganizationRepository organizationRepository;
  private final UuidGenerator uuidGenerator;
  private final PermissionChecker permissionChecker;

  public AssignMembershipUseCase(
      MembershipRepository membershipRepository,
      OrganizationRepository organizationRepository,
      UuidGenerator uuidGenerator,
      PermissionChecker permissionChecker,
      AuditEventRepository auditEventRepository
  ) {
    super(auditEventRepository);
    this.membershipRepository = Objects.requireNonNull(membershipRepository, "membershipRepository");
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.uuidGenerator = Objects.requireNonNull(uuidGenerator, "uuidGenerator");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
  }

  @Override
  protected void authorize(AssignMembershipCommand command) {
    boolean hasPlatformMembership = command.actor().memberships().stream()
        .anyMatch(m -> m.organizationType() == OrganizationType.PLATFORM
            && permissionChecker.hasPermission(m, Permission.MEMBERSHIP_CREATE));

    if (!hasPlatformMembership) {
      throw new AccessDeniedException("Only platform users can assign memberships");
    }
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
        command.status(),
        membership
    );
  }

  @Override
  protected Optional<AuditSnapshot> captureAuditSnapshot(
      AssignMembershipCommand command,
      AssignMembershipResult result
  ) {
    return Optional.of(AuditSnapshot.forCreate(
        result.membershipId().value().toString(),
        result.membership(),
        toActorInfo(command.actor())
    ));
  }
}
