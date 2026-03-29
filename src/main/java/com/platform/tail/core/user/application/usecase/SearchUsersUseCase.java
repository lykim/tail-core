package com.platform.tail.core.user.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.application.query.SearchUsersQuery;
import com.platform.tail.core.user.application.result.SearchUsersResult;
import com.platform.tail.core.user.domain.ActorMembership;
import com.platform.tail.core.user.domain.User;
import com.platform.tail.core.user.outport.UserRepository;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class SearchUsersUseCase
    extends AuthorizedUseCase<SearchUsersQuery, SearchUsersResult> {

  private final UserRepository userRepository;
  private final OrganizationRepository organizationRepository;
  private final PermissionChecker permissionChecker;

  public SearchUsersUseCase(
      UserRepository userRepository,
      OrganizationRepository organizationRepository,
      PermissionChecker permissionChecker,
      AuditEventRepository auditEventRepository
  ) {
    super(auditEventRepository);
    this.userRepository = Objects.requireNonNull(userRepository, "userRepository");
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
  }

  @Override
  protected void authorize(SearchUsersQuery query) {
    boolean hasPermission = query.actor().memberships().stream()
        .anyMatch(m -> permissionChecker.hasPermission(m, Permission.USER_VIEW));

    if (!hasPermission) {
      throw new AccessDeniedException("No permission to search users");
    }
  }

  @Override
  protected SearchUsersResult doExecute(SearchUsersQuery query) {
    boolean hasPlatformMembership = query.actor().memberships().stream()
        .anyMatch(m -> m.organizationType() == OrganizationType.PLATFORM);

    if (hasPlatformMembership) {
      List<User> users = userRepository.searchByUsernamePrefix(
          query.usernamePrefix(),
          query.limit()
      );
      return new SearchUsersResult(users);
    }

    Set<OrganizationId> scopeOrgIds = new LinkedHashSet<>();
    for (ActorMembership membership : query.actor().memberships()) {
      List<Organization> orgAndDescendants = organizationRepository
          .findByIdIncludingDescendants(membership.organizationId());
      for (Organization org : orgAndDescendants) {
        scopeOrgIds.add(org.id());
      }
    }

    if (scopeOrgIds.isEmpty()) {
      return new SearchUsersResult(List.of());
    }

    List<User> users = userRepository.searchByUsernameInOrganizations(
        query.usernamePrefix(),
        new ArrayList<>(scopeOrgIds),
        query.limit()
    );

    return new SearchUsersResult(users);
  }
}
