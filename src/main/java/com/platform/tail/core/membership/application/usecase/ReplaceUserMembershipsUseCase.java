package com.platform.tail.core.membership.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.membership.application.command.ReplaceUserMembershipsCommand;
import com.platform.tail.core.membership.application.result.ReplaceUserMembershipsResult;
import com.platform.tail.core.membership.domain.Membership;
import com.platform.tail.core.membership.domain.MembershipId;
import com.platform.tail.core.membership.outport.MembershipRepository;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.shared.outport.UuidGenerator;
import com.platform.tail.core.audit.domain.AuditSnapshot;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ReplaceUserMembershipsUseCase
    extends AuthorizedUseCase<ReplaceUserMembershipsCommand, ReplaceUserMembershipsResult> {

  private final MembershipRepository membershipRepository;
  private final UuidGenerator uuidGenerator;
  private final PermissionChecker permissionChecker;

  public ReplaceUserMembershipsUseCase(
      MembershipRepository membershipRepository,
      UuidGenerator uuidGenerator,
      PermissionChecker permissionChecker,
      AuditEventRepository auditEventRepository
  ) {
    super(auditEventRepository);
    this.membershipRepository = Objects.requireNonNull(membershipRepository, "membershipRepository");
    this.uuidGenerator = Objects.requireNonNull(uuidGenerator, "uuidGenerator");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
  }

  @Override
  protected void authorize(ReplaceUserMembershipsCommand command) {
    boolean hasPlatformMembership = command.actor().memberships().stream()
        .anyMatch(m -> m.organizationType() == OrganizationType.PLATFORM
            && permissionChecker.hasPermission(m, Permission.MEMBERSHIP_CREATE));

    if (!hasPlatformMembership) {
      throw new AccessDeniedException("Only platform users can replace memberships");
    }
  }

  @Override
  protected ReplaceUserMembershipsResult doExecute(ReplaceUserMembershipsCommand command) {
    List<Membership> beforeMemberships = membershipRepository.findByUserId(command.targetUserId());
    membershipRepository.deleteByUserId(command.targetUserId());

    List<String> assignedOrgIds = new ArrayList<>();
    List<Membership> afterMemberships = new ArrayList<>();

    for (ReplaceUserMembershipsCommand.MembershipEntry entry : command.memberships()) {
      Membership membership = new Membership(
          MembershipId.of(uuidGenerator.generate()),
          command.targetUserId(),
          entry.organizationId(),
          entry.role(),
          entry.status()
      );
      membershipRepository.save(membership);
      assignedOrgIds.add(entry.organizationId().value().toString());
      afterMemberships.add(membership);
    }

    return new ReplaceUserMembershipsResult(
        assignedOrgIds.size(),
        assignedOrgIds,
        beforeMemberships,
        afterMemberships
    );
  }

  @Override
  protected Optional<AuditSnapshot> captureAuditSnapshot(
      ReplaceUserMembershipsCommand command,
      ReplaceUserMembershipsResult result
  ) {
    return Optional.of(AuditSnapshot.forUpdate(
        command.targetUserId().value().toString(),
        Membership.class,
        result.before(),
        result.after(),
        toActorInfo(command.actor())
    ));
  }
}
