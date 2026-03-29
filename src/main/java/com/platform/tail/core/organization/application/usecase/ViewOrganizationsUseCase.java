package com.platform.tail.core.organization.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.organization.application.query.OrganizationFilter;
import com.platform.tail.core.organization.application.query.OrganizationSortField;
import com.platform.tail.core.organization.application.query.ViewOrganizationsQuery;
import com.platform.tail.core.organization.application.result.ViewOrganizationsResult;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.shared.query.PageRequest;
import com.platform.tail.core.shared.query.PageResult;
import com.platform.tail.core.shared.query.SortDirection;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.domain.ActorMembership;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

public final class ViewOrganizationsUseCase
    extends AuthorizedUseCase<ViewOrganizationsQuery, ViewOrganizationsResult> {

  private final OrganizationRepository organizationRepository;
  private final PermissionChecker permissionChecker;

  public ViewOrganizationsUseCase(
      OrganizationRepository organizationRepository,
      PermissionChecker permissionChecker,
      AuditEventRepository auditEventRepository
  ) {
    super(auditEventRepository);
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
  }

  @Override
  protected void authorize(ViewOrganizationsQuery query) {
    if (!permissionChecker.hasAnyPermission(query.actor(), Permission.ORGANIZATION_VIEW)) {
      throw new AccessDeniedException("Requires permission " + Permission.ORGANIZATION_VIEW.value());
    }
    
    // AGENT-only membership cannot access this feature
    boolean hasNonAgentMembership = query.actor().memberships().stream()
        .filter(m -> permissionChecker.hasPermission(m, Permission.ORGANIZATION_VIEW))
        .anyMatch(m -> m.organizationType() != OrganizationType.AGENT);
    
    if (!hasNonAgentMembership) {
      throw new AccessDeniedException("Agent-only membership cannot view organization list");
    }
  }

  @Override
  protected ViewOrganizationsResult doExecute(ViewOrganizationsQuery query) {
    Set<OrganizationId> visibleOrgIds = new HashSet<>();
    boolean hasPlatformAccess = false;
    boolean hasMerchantAccess = false;

    for (ActorMembership membership : query.actor().memberships()) {
      if (!permissionChecker.hasPermission(membership, Permission.ORGANIZATION_VIEW)) {
        continue;
      }

      if (membership.organizationType() == OrganizationType.PLATFORM) {
        hasPlatformAccess = true;
        break;
      }
      
      if (membership.organizationType() == OrganizationType.MERCHANT) {
        hasMerchantAccess = true;
      }

      List<Organization> scopedOrgs = organizationRepository.findByIdIncludingDescendants(
          membership.organizationId()
      );
      scopedOrgs.forEach(org -> visibleOrgIds.add(org.id()));
    }

    List<Organization> allOrgs = hasPlatformAccess
        ? organizationRepository.findAll()
        : organizationRepository.findAll().stream()
            .filter(org -> visibleOrgIds.contains(org.id()))
            .toList();

    Stream<Organization> stream = allOrgs.stream();

    stream = applyFilter(stream, query.filter());
    stream = applySort(stream, query.sortBy(), query.sortDir());

    List<Organization> filtered = stream.toList();
    long totalItems = filtered.size();

    List<Organization> paged = applyPagination(filtered, query.pageRequest());

    List<OrganizationType> allowedTypes = determineAllowedTypes(hasPlatformAccess, hasMerchantAccess);

    return new ViewOrganizationsResult(
        PageResult.of(paged, query.pageRequest(), totalItems),
        allowedTypes
    );
  }
  
  private List<OrganizationType> determineAllowedTypes(boolean hasPlatformAccess, boolean hasMerchantAccess) {
    if (hasPlatformAccess) {
      return List.of(OrganizationType.PLATFORM, OrganizationType.MERCHANT, OrganizationType.AGENT);
    }
    if (hasMerchantAccess) {
      return List.of(OrganizationType.MERCHANT, OrganizationType.AGENT);
    }
    return List.of();
  }

  private Stream<Organization> applyFilter(Stream<Organization> stream, OrganizationFilter filter) {
    if (filter.hasSearch()) {
      String searchLower = filter.search().toLowerCase();
      stream = stream.filter(org ->
          org.name().value().toLowerCase().contains(searchLower) ||
          org.code().value().toLowerCase().contains(searchLower)
      );
    }
    if (filter.hasType()) {
      stream = stream.filter(org -> org.type() == filter.type());
    }
    if (filter.hasStatus()) {
      stream = stream.filter(org -> org.status() == filter.status());
    }
    if (filter.hasParentId()) {
      stream = stream.filter(org -> filter.parentId().equals(org.parentId()));
    }
    return stream;
  }

  private Stream<Organization> applySort(Stream<Organization> stream, OrganizationSortField sortBy, SortDirection sortDir) {
    Comparator<Organization> comparator = switch (sortBy) {
      case NAME -> Comparator.comparing(org -> org.name().value().toLowerCase());
      case CODE -> Comparator.comparing(org -> org.code().value().toLowerCase());
      case TYPE -> Comparator.comparing(org -> org.type().ordinal());
      case STATUS -> Comparator.comparing(org -> org.status().ordinal());
    };

    if (sortDir == SortDirection.DESC) {
      comparator = comparator.reversed();
    }

    return stream.sorted(comparator);
  }

  private List<Organization> applyPagination(List<Organization> list, PageRequest pageRequest) {
    int offset = pageRequest.offset();
    int size = pageRequest.size();

    if (offset >= list.size()) {
      return List.of();
    }

    int end = Math.min(offset + size, list.size());
    return list.subList(offset, end);
  }
}
