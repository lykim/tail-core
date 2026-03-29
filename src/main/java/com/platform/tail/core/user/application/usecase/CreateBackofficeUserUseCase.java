package com.platform.tail.core.user.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.membership.domain.Membership;
import com.platform.tail.core.membership.domain.MembershipId;
import com.platform.tail.core.membership.domain.MembershipStatus;
import com.platform.tail.core.membership.outport.MembershipRepository;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.shared.outport.UuidGenerator;
import com.platform.tail.core.audit.domain.AuditSnapshot;
import com.platform.tail.core.audit.outport.AuditEventRepository;
import com.platform.tail.core.shared.usecase.AuthorizedUseCase;
import com.platform.tail.core.user.application.command.CreateBackofficeUserCommand;
import com.platform.tail.core.user.application.command.CreateBackofficeUserCommand.MembershipAssignment;
import com.platform.tail.core.user.application.result.CreateBackofficeUserResult;
import com.platform.tail.core.user.application.result.CreateBackofficeUserResult.CreatedMembership;
import com.platform.tail.core.user.domain.ActorMembership;
import com.platform.tail.core.user.domain.PasswordHash;
import com.platform.tail.core.user.domain.User;
import com.platform.tail.core.user.domain.UserId;
import com.platform.tail.core.user.outport.PasswordHasher;
import com.platform.tail.core.user.outport.UserRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class CreateBackofficeUserUseCase
    extends AuthorizedUseCase<CreateBackofficeUserCommand, CreateBackofficeUserResult> {

  private final UserRepository userRepository;
  private final PasswordHasher passwordHasher;
  private final UuidGenerator uuidGenerator;
  private final PermissionChecker permissionChecker;
  private final OrganizationRepository organizationRepository;
  private final MembershipRepository membershipRepository;

  public CreateBackofficeUserUseCase(
      UserRepository userRepository,
      PasswordHasher passwordHasher,
      UuidGenerator uuidGenerator,
      PermissionChecker permissionChecker,
      OrganizationRepository organizationRepository,
      MembershipRepository membershipRepository,
      AuditEventRepository auditEventRepository
  ) {
    super(auditEventRepository);
    this.userRepository = Objects.requireNonNull(userRepository, "userRepository");
    this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
    this.uuidGenerator = Objects.requireNonNull(uuidGenerator, "uuidGenerator");
    this.permissionChecker = Objects.requireNonNull(permissionChecker, "permissionChecker");
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.membershipRepository = Objects.requireNonNull(membershipRepository, "membershipRepository");
  }

  @Override
  protected void authorize(CreateBackofficeUserCommand command) {
    if (!permissionChecker.hasAnyPermission(command.actor(), Permission.USER_CREATE)) {
      throw new AccessDeniedException("Requires permission " + Permission.USER_CREATE.value());
    }
  }

  @Override
  protected CreateBackofficeUserResult doExecute(CreateBackofficeUserCommand command) {
    if (userRepository.existsByUsername(command.username())) {
      throw new IllegalArgumentException("Username already exists: " + command.username().value());
    }

    // Validate all membership assignments are within actor's scope
    Set<OrganizationId> assignableOrgIds = getAssignableOrganizationIds(command.actor());
    for (MembershipAssignment assignment : command.memberships()) {
      if (!assignableOrgIds.contains(assignment.organizationId())) {
        throw new IllegalArgumentException("Organization out of scope: " + assignment.organizationId().value());
      }
    }

    // Create user
    UserId userId = UserId.of(uuidGenerator.generate());
    PasswordHash passwordHash = passwordHasher.hash(command.plainPassword());
    User user = new User(userId, command.username(), passwordHash, command.status());
    userRepository.save(user);

    // Create memberships
    List<CreatedMembership> createdMemberships = new ArrayList<>();
    for (MembershipAssignment assignment : command.memberships()) {
      MembershipId membershipId = MembershipId.of(uuidGenerator.generate());
      Membership membership = new Membership(
          membershipId,
          userId,
          assignment.organizationId(),
          assignment.role(),
          MembershipStatus.ACTIVE
      );
      membershipRepository.save(membership);
      createdMemberships.add(new CreatedMembership(membershipId, assignment.organizationId(), assignment.role()));
    }

    return new CreateBackofficeUserResult(userId, command.username(), command.status(), createdMemberships, user);
  }

  private Set<OrganizationId> getAssignableOrganizationIds(com.platform.tail.core.user.domain.AuthenticatedUser actor) {
    Set<OrganizationId> assignableOrgIds = new HashSet<>();
    boolean hasPlatformAccess = false;

    for (ActorMembership membership : actor.memberships()) {
      if (!permissionChecker.hasPermission(membership, Permission.USER_CREATE)) {
        continue;
      }

      if (membership.organizationType() == OrganizationType.PLATFORM) {
        hasPlatformAccess = true;
        break;
      }

      if (membership.organizationType() == OrganizationType.MERCHANT) {
        List<Organization> scopedOrgs = organizationRepository.findByIdIncludingDescendants(
            membership.organizationId()
        );
        scopedOrgs.forEach(org -> assignableOrgIds.add(org.id()));
      }

      if (membership.organizationType() == OrganizationType.AGENT) {
        assignableOrgIds.add(membership.organizationId());
      }
    }

    if (hasPlatformAccess) {
      // Platform can assign to any org except PLATFORM itself
      organizationRepository.findAll().stream()
          .filter(org -> org.type() != OrganizationType.PLATFORM)
          .forEach(org -> assignableOrgIds.add(org.id()));
    }

    return assignableOrgIds;
  }

  @Override
  protected Optional<AuditSnapshot> captureAuditSnapshot(
      CreateBackofficeUserCommand command,
      CreateBackofficeUserResult result
  ) {
    return Optional.of(AuditSnapshot.forCreate(
        result.userId().value().toString(),
        result.user(),
        toActorInfo(command.actor())
    ));
  }
}
