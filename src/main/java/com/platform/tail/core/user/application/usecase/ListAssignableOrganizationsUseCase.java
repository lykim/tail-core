package com.platform.tail.core.user.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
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
import com.platform.tail.core.user.application.query.ListAssignableOrganizationsQuery;
import com.platform.tail.core.user.application.query.ListAssignableOrganizationsQuery.AssignableOrgSortField;
import com.platform.tail.core.user.application.result.ListAssignableOrganizationsResult;
import com.platform.tail.core.user.application.result.ListAssignableOrganizationsResult.AssignableOrganization;
import com.platform.tail.core.user.domain.ActorMembership;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class ListAssignableOrganizationsUseCase
    extends AuthorizedUseCase<ListAssignableOrganizationsQuery, ListAssignableOrganizationsResult> {

  private final OrganizationRepository organizationRepository;
  private final PermissionChecker permissionChecker;

  public ListAssignableOrganizationsUseCase(
      OrganizationRepository organizationRepository,
      PermissionChecker permissionChecker,
      AuditEventRepository auditEventRepository
  ) {
    super(auditEventRepository);
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
  }

  @Override
  protected void authorize(ListAssignableOrganizationsQuery query) {
    if (!permissionChecker.hasAnyPermission(query.actor(), Permission.USER_CREATE)) {
      throw new AccessDeniedException("Requires permission " + Permission.USER_CREATE.value());
    }
  }

  @Override
  protected ListAssignableOrganizationsResult doExecute(ListAssignableOrganizationsQuery query) {
    Set<OrganizationId> assignableOrgIds = new HashSet<>();
    boolean hasPlatformAccess = false;
    boolean hasMerchantAccess = false;

    for (ActorMembership membership : query.actor().memberships()) {
      if (!permissionChecker.hasPermission(membership, Permission.USER_CREATE)) {
        continue;
      }

      if (membership.organizationType() == OrganizationType.PLATFORM) {
        hasPlatformAccess = true;
        break;
      }

      if (membership.organizationType() == OrganizationType.MERCHANT) {
        hasMerchantAccess = true;
        // Add merchant itself and all its descendants (agents)
        List<Organization> scopedOrgs = organizationRepository.findByIdIncludingDescendants(
            membership.organizationId()
        );
        scopedOrgs.forEach(org -> assignableOrgIds.add(org.id()));
      }

      if (membership.organizationType() == OrganizationType.AGENT) {
        // Agent can only assign to itself
        assignableOrgIds.add(membership.organizationId());
      }
    }

    // Build parent name lookup
    Map<OrganizationId, Organization> allOrgsMap = organizationRepository.findAll().stream()
        .collect(Collectors.toMap(Organization::id, Function.identity()));

    // Get assignable organizations (exclude PLATFORM - only system can assign to platform)
    List<Organization> assignableOrgs;
    if (hasPlatformAccess) {
      assignableOrgs = organizationRepository.findAll().stream()
          .filter(org -> org.type() != OrganizationType.PLATFORM)
          .toList();
    } else {
      assignableOrgs = organizationRepository.findAll().stream()
          .filter(org -> assignableOrgIds.contains(org.id()))
          .filter(org -> org.type() != OrganizationType.PLATFORM)
          .toList();
    }

    // Apply filters
    Stream<Organization> stream = assignableOrgs.stream();
    
    if (query.search() != null && !query.search().isBlank()) {
      String searchLower = query.search().toLowerCase();
      stream = stream.filter(org ->
          org.name().value().toLowerCase().contains(searchLower) ||
          org.code().value().toLowerCase().contains(searchLower)
      );
    }
    
    if (query.type() != null) {
      stream = stream.filter(org -> org.type() == query.type());
    }

    // Apply sorting
    stream = applySort(stream, query.sortBy(), query.sortDir());

    List<Organization> filtered = stream.toList();
    long totalItems = filtered.size();

    // Apply pagination
    List<Organization> paged = applyPagination(filtered, query.pageRequest());

    // Convert to result DTOs
    List<AssignableOrganization> items = paged.stream()
        .map(org -> toAssignableOrganization(org, allOrgsMap))
        .toList();

    List<OrganizationType> allowedTypes = determineAllowedTypes(hasPlatformAccess, hasMerchantAccess);

    return new ListAssignableOrganizationsResult(
        PageResult.of(items, query.pageRequest(), totalItems),
        allowedTypes
    );
  }

  private AssignableOrganization toAssignableOrganization(Organization org, Map<OrganizationId, Organization> allOrgsMap) {
    String parentName = null;
    if (org.parentId() != null) {
      Organization parent = allOrgsMap.get(org.parentId());
      if (parent != null) {
        parentName = parent.name().value();
      }
    }
    return new AssignableOrganization(
        org.id().value().toString(),
        org.name().value(),
        org.code().value(),
        org.type(),
        parentName
    );
  }

  private Stream<Organization> applySort(Stream<Organization> stream, AssignableOrgSortField sortBy, SortDirection sortDir) {
    Comparator<Organization> comparator = switch (sortBy) {
      case NAME -> Comparator.comparing(org -> org.name().value().toLowerCase());
      case CODE -> Comparator.comparing(org -> org.code().value().toLowerCase());
      case TYPE -> Comparator.comparing(org -> org.type().ordinal());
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
    return new ArrayList<>(list.subList(offset, end));
  }

  private List<OrganizationType> determineAllowedTypes(boolean hasPlatformAccess, boolean hasMerchantAccess) {
    if (hasPlatformAccess) {
      return List.of(OrganizationType.MERCHANT, OrganizationType.AGENT);
    }
    if (hasMerchantAccess) {
      return List.of(OrganizationType.MERCHANT, OrganizationType.AGENT);
    }
    // Agent only
    return List.of(OrganizationType.AGENT);
  }
}
