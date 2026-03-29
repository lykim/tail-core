package com.platform.tail.core.membership.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.membership.application.query.ViewUserMembershipsQuery;
import com.platform.tail.core.membership.application.result.ViewUserMembershipsResult;
import com.platform.tail.core.membership.domain.Membership;
import com.platform.tail.core.membership.outport.MembershipRepository;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;

import java.util.List;
import java.util.Objects;

public final class ViewUserMembershipsUseCase
    extends AuthorizedUseCase<ViewUserMembershipsQuery, ViewUserMembershipsResult> {

  private final MembershipRepository membershipRepository;
  private final OrganizationRepository organizationRepository;
  private final PermissionChecker permissionChecker;

  public ViewUserMembershipsUseCase(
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
  protected void authorize(ViewUserMembershipsQuery query) {
    boolean hasPlatformMembership = query.actor().memberships().stream()
        .anyMatch(m -> m.organizationType() == OrganizationType.PLATFORM
            && permissionChecker.hasPermission(m, Permission.MEMBERSHIP_VIEW));

    if (!hasPlatformMembership) {
      throw new AccessDeniedException("Only platform users can view user memberships");
    }
  }

  @Override
  protected ViewUserMembershipsResult doExecute(ViewUserMembershipsQuery query) {
    List<Membership> memberships = membershipRepository.findByUserId(query.targetUserId());

    List<ViewUserMembershipsResult.MembershipItem> items = memberships.stream()
        .map(m -> {
          Organization org = organizationRepository.findById(m.organizationId()).orElse(null);
          return new ViewUserMembershipsResult.MembershipItem(
              m.organizationId(),
              org != null ? org.name().value() : "Unknown",
              org != null ? org.code().value() : "",
              org != null ? org.type() : null,
              m.role(),
              m.status()
          );
        })
        .toList();

    return new ViewUserMembershipsResult(items);
  }
}
