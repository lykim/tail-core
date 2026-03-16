package com.platform.tail.core.user.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.membership.domain.Membership;
import com.platform.tail.core.membership.domain.MembershipStatus;
import com.platform.tail.core.membership.outport.MembershipRepository;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.user.application.command.LoginCommand;
import com.platform.tail.core.user.application.exception.InvalidCredentialsException;
import com.platform.tail.core.user.application.result.LoginResult;
import com.platform.tail.core.user.domain.ActorMembership;
import com.platform.tail.core.user.domain.AuthenticatedUser;
import com.platform.tail.core.user.domain.User;
import com.platform.tail.core.user.domain.UserStatus;
import com.platform.tail.core.user.outport.JwtTokenService;
import com.platform.tail.core.user.outport.PasswordHasher;
import com.platform.tail.core.user.outport.UserRepository;
import com.platform.tail.core.shared.usecase.UseCase;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class LoginUseCase implements UseCase<LoginCommand, LoginResult> {
  private final UserRepository userRepository;
  private final PasswordHasher passwordHasher;
  private final JwtTokenService jwtTokenService;
  private final MembershipRepository membershipRepository;
  private final OrganizationRepository organizationRepository;
  private final RolePermissionProvider rolePermissionProvider;

  public LoginUseCase(
      UserRepository userRepository,
      PasswordHasher passwordHasher,
      JwtTokenService jwtTokenService,
      MembershipRepository membershipRepository,
      OrganizationRepository organizationRepository,
      RolePermissionProvider rolePermissionProvider
  ) {
    this.userRepository = Objects.requireNonNull(userRepository, "userRepository");
    this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
    this.jwtTokenService = Objects.requireNonNull(jwtTokenService, "jwtTokenService");
    this.membershipRepository = Objects.requireNonNull(membershipRepository, "membershipRepository");
    this.organizationRepository = Objects.requireNonNull(organizationRepository, "organizationRepository");
    this.rolePermissionProvider = Objects.requireNonNull(rolePermissionProvider, "rolePermissionProvider");
  }

  @Override
  public LoginResult execute(LoginCommand command) {
    Objects.requireNonNull(command, "command");

    User user = userRepository
        .findByUsername(command.username())
        .orElseThrow(InvalidCredentialsException::new);

    if (user.status() != UserStatus.ACTIVE) {
      throw new InvalidCredentialsException();
    }

    if (!passwordHasher.matches(command.password(), user.passwordHash())) {
      throw new InvalidCredentialsException();
    }

    List<Membership> activeMemberships = membershipRepository.findByUserId(user.id()).stream()
        .filter(m -> m.status() == MembershipStatus.ACTIVE)
        .toList();

    List<ActorMembership> actorMemberships = new ArrayList<>();
    List<LoginResult.MembershipPermissions> membershipPermissions = new ArrayList<>();

    for (Membership membership : activeMemberships) {
      organizationRepository.findById(membership.organizationId()).ifPresent(org -> {
        ActorMembership am = new ActorMembership(org.id(), org.type(), membership.role());
        actorMemberships.add(am);

        Set<Permission> permissions = rolePermissionProvider.getPermissions(membership.role(), org.type());
        membershipPermissions.add(new LoginResult.MembershipPermissions(
            org.id(), org.type(), membership.role(), permissions
        ));
      });
    }

    AuthenticatedUser authenticatedUser = new AuthenticatedUser(user.id(), user.username(), actorMemberships);
    String token = jwtTokenService.issue(authenticatedUser);

    return new LoginResult(token, membershipPermissions);
  }
}
