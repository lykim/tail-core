package com.platform.tail.core.organization.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.organization.application.query.ViewOrganizationHierarchyQuery;
import com.platform.tail.core.organization.application.result.ViewOrganizationHierarchyResult;
import com.platform.tail.core.organization.application.result.ViewOrganizationHierarchyResult.OrganizationNode;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.domain.ActorMembership;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public final class ViewOrganizationHierarchyUseCase
    extends AuthorizedUseCase<ViewOrganizationHierarchyQuery, ViewOrganizationHierarchyResult> {

  private final OrganizationRepository organizationRepository;
  private final PermissionChecker permissionChecker;

  public ViewOrganizationHierarchyUseCase(
      OrganizationRepository organizationRepository,
      PermissionChecker permissionChecker,
      AuditEventRepository auditEventRepository
  ) {
    super(auditEventRepository);
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
  }

  @Override
  protected void authorize(ViewOrganizationHierarchyQuery query) {
    if (!permissionChecker.hasAnyPermission(query.actor(), Permission.ORGANIZATION_VIEW)) {
      throw new AccessDeniedException("Requires permission " + Permission.ORGANIZATION_VIEW.value());
    }

    if (query.rootOrganizationId() != null) {
      boolean hasScope = query.actor().memberships().stream()
          .anyMatch(m -> {
            if (!permissionChecker.hasPermission(m, Permission.ORGANIZATION_VIEW)) {
              return false;
            }
            if (m.organizationType() == OrganizationType.PLATFORM) {
              return true;
            }
            return organizationRepository.isEqualOrDescendant(m.organizationId(), query.rootOrganizationId());
          });

      if (!hasScope) {
        throw new AccessDeniedException("Root organization is outside actor's scope");
      }
    }
  }

  @Override
  protected ViewOrganizationHierarchyResult doExecute(ViewOrganizationHierarchyQuery query) {
    List<Organization> organizations = getVisibleOrganizations(query);

    Map<OrganizationId, List<Organization>> childrenByParent = organizations.stream()
        .filter(o -> o.parentId() != null)
        .collect(Collectors.groupingBy(Organization::parentId));

    List<OrganizationNode> rootNodes = new ArrayList<>();

    if (query.rootOrganizationId() != null) {
      Organization root = organizations.stream()
          .filter(o -> o.id().equals(query.rootOrganizationId()))
          .findFirst()
          .orElse(null);
      if (root != null) {
        rootNodes.add(buildNode(root, childrenByParent));
      }
    } else {
      List<Organization> roots = organizations.stream()
          .filter(o -> o.parentId() == null || !containsOrg(organizations, o.parentId()))
          .toList();
      for (Organization root : roots) {
        rootNodes.add(buildNode(root, childrenByParent));
      }
    }

    return new ViewOrganizationHierarchyResult(rootNodes);
  }

  private List<Organization> getVisibleOrganizations(ViewOrganizationHierarchyQuery query) {
    if (query.rootOrganizationId() != null) {
      return organizationRepository.findByIdIncludingDescendants(query.rootOrganizationId());
    }

    for (ActorMembership membership : query.actor().memberships()) {
      if (!permissionChecker.hasPermission(membership, Permission.ORGANIZATION_VIEW)) {
        continue;
      }
      if (membership.organizationType() == OrganizationType.PLATFORM) {
        return organizationRepository.findAll();
      }
    }

    List<Organization> result = new ArrayList<>();
    for (ActorMembership membership : query.actor().memberships()) {
      if (permissionChecker.hasPermission(membership, Permission.ORGANIZATION_VIEW)) {
        result.addAll(organizationRepository.findByIdIncludingDescendants(membership.organizationId()));
      }
    }
    return result;
  }

  private OrganizationNode buildNode(Organization org, Map<OrganizationId, List<Organization>> childrenByParent) {
    List<Organization> children = childrenByParent.getOrDefault(org.id(), List.of());
    List<OrganizationNode> childNodes = children.stream()
        .map(child -> buildNode(child, childrenByParent))
        .toList();
    return new OrganizationNode(org, childNodes);
  }

  private boolean containsOrg(List<Organization> orgs, OrganizationId id) {
    return orgs.stream().anyMatch(o -> o.id().equals(id));
  }
}
