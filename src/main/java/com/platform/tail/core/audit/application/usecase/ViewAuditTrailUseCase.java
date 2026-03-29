package com.platform.tail.core.audit.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.audit.application.query.ViewAuditTrailQuery;
import com.platform.tail.core.audit.application.result.ViewAuditTrailResult;
import com.platform.tail.core.audit.domain.AuditEvent;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.shared.query.PageResult;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.domain.ActorMembership;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public final class ViewAuditTrailUseCase
    extends AuthorizedUseCase<ViewAuditTrailQuery, ViewAuditTrailResult> {

  private final AuditEventRepository auditEventRepository;
  private final OrganizationRepository organizationRepository;
  private final PermissionChecker permissionChecker;

  public ViewAuditTrailUseCase(
      AuditEventRepository auditEventRepository,
      OrganizationRepository organizationRepository,
      PermissionChecker permissionChecker
  ) {
    super(auditEventRepository);
    this.auditEventRepository = Objects.requireNonNull(auditEventRepository, "auditEventRepository");
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
  }

  @Override
  protected void authorize(ViewAuditTrailQuery query) {
    var actor = query.actor();

    boolean hasPermission = actor.memberships().stream()
        .anyMatch(m -> {
          if (m.organizationType() == OrganizationType.MERCHANT && 
              m.role().name().equals("OPERATOR")) {
            return false;
          }
          if (m.organizationType() == OrganizationType.AGENT && 
              m.role().name().equals("OPERATOR")) {
            return false;
          }
          return permissionChecker.hasPermission(m, Permission.AUDIT_VIEW);
        });

    if (!hasPermission) {
      throw new AccessDeniedException("No permission to view audit trail");
    }
  }

  @Override
  protected ViewAuditTrailResult doExecute(ViewAuditTrailQuery query) {
    Set<String> allowedOrgIds = determineAllowedOrganizationIds(query);

    PageResult<AuditEvent> page = auditEventRepository.findAll(
        query.pageRequest(),
        query.filter(),
        query.sortBy(),
        query.sortDir(),
        allowedOrgIds
    );

    return new ViewAuditTrailResult(page);
  }

  /**
   * Determines which organization IDs the actor can view audit events for.
   * 
   * Authorization logic:
   * - PLATFORM: can see all audit events (returns null = no filter)
   * - MERCHANT: can see audit events by users with membership to:
   *   - the same merchant organization
   *   - any child agent organizations under this merchant
   * - AGENT: can see audit events by users with membership to the same agent organization only
   */
  private Set<String> determineAllowedOrganizationIds(ViewAuditTrailQuery query) {
    Set<String> allowedOrgIds = new HashSet<>();

    for (ActorMembership membership : query.actor().memberships()) {
      if (membership.organizationType() == OrganizationType.PLATFORM) {
        // Platform users can see all audit events
        return null;
      }

      if (membership.organizationType() == OrganizationType.MERCHANT) {
        // Merchant users can see:
        // 1. Audit events by users with membership to the same merchant
        allowedOrgIds.add(membership.organizationId().value().toString());
        
        // 2. Audit events by users with membership to child agents
        var descendants = organizationRepository.findByIdIncludingDescendants(membership.organizationId());
        for (var org : descendants) {
          if (org.type() == OrganizationType.AGENT) {
            allowedOrgIds.add(org.id().value().toString());
          }
        }
      }

      if (membership.organizationType() == OrganizationType.AGENT) {
        // Agent users can only see audit events by users with membership to the same agent
        allowedOrgIds.add(membership.organizationId().value().toString());
      }
    }

    return allowedOrgIds;
  }
}
