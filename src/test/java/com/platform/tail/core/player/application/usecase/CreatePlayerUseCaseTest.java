package com.platform.tail.core.player.application.usecase;

import com.platform.tail.core.accesscontrol.domain.Permission;
import com.platform.tail.core.accesscontrol.domain.PermissionChecker;
import com.platform.tail.core.accesscontrol.outport.RolePermissionProvider;
import com.platform.tail.core.membership.domain.MembershipRole;
import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationCode;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.organization.domain.OrganizationName;
import com.platform.tail.core.organization.domain.OrganizationStatus;
import com.platform.tail.core.organization.domain.OrganizationType;
import com.platform.tail.core.organization.outport.OrganizationRepository;
import com.platform.tail.core.player.application.command.CreatePlayerCommand;
import com.platform.tail.core.player.application.result.CreatePlayerResult;
import com.platform.tail.core.player.domain.Player;
import com.platform.tail.core.player.domain.PlayerId;
import com.platform.tail.core.player.domain.PlayerStatus;
import com.platform.tail.core.player.outport.PlayerRepository;
import com.platform.tail.core.shared.exception.AccessDeniedException;
import com.platform.tail.core.user.domain.ActorMembership;
import com.platform.tail.core.user.domain.AuthenticatedUser;
import com.platform.tail.core.user.domain.UserId;
import com.platform.tail.core.user.domain.Username;
import com.platform.tail.core.shared.test.NoOpAuditEventRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class CreatePlayerUseCaseTest {

  private static final OrganizationId PLATFORM_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000001"));
  private static final OrganizationId MERCHANT_A_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000002"));
  private static final OrganizationId AGENT_A1_ID = OrganizationId.of(UUID.fromString("00000000-0000-0000-0000-000000000003"));

  private static final Organization PLATFORM = new Organization(
      PLATFORM_ID, OrganizationType.PLATFORM, null,
      OrganizationName.of("Platform"), OrganizationCode.of("PLATFORM"), OrganizationStatus.ACTIVE
  );
  private static final Organization MERCHANT_A = new Organization(
      MERCHANT_A_ID, OrganizationType.MERCHANT, PLATFORM_ID,
      OrganizationName.of("Merchant A"), OrganizationCode.of("MCH-A"), OrganizationStatus.ACTIVE
  );
  private static final Organization AGENT_A1 = new Organization(
      AGENT_A1_ID, OrganizationType.AGENT, MERCHANT_A_ID,
      OrganizationName.of("Agent A1"), OrganizationCode.of("AGT-A1"), OrganizationStatus.ACTIVE
  );

  private static final UUID GENERATED_ID = UUID.fromString("00000000-0000-0000-0000-000000000099");

  private static final AuthenticatedUser PLATFORM_ADMIN = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000010")),
      Username.of("admin"),
      List.of(new ActorMembership(PLATFORM_ID, OrganizationType.PLATFORM, MembershipRole.ADMIN))
  );

  private static final AuthenticatedUser MERCHANT_ADMIN = new AuthenticatedUser(
      UserId.of(UUID.fromString("00000000-0000-0000-0000-000000000020")),
      Username.of("merchant.admin"),
      List.of(new ActorMembership(MERCHANT_A_ID, OrganizationType.MERCHANT, MembershipRole.ADMIN))
  );

  @Test
  void shouldCreatePlayerSuccessfully() {
    InMemoryOrganizationRepository orgRepo = new InMemoryOrganizationRepository();
    orgRepo.save(MERCHANT_A);

    InMemoryPlayerRepository playerRepo = new InMemoryPlayerRepository();

    CreatePlayerUseCase useCase = new CreatePlayerUseCase(
        playerRepo, orgRepo, () -> GENERATED_ID, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository()
    );

    CreatePlayerResult result = useCase.execute(new CreatePlayerCommand(
        "player1", null, "Player One", MERCHANT_A_ID, null, PLATFORM_ADMIN
    ));

    assertNotNull(result);
    assertEquals(GENERATED_ID, result.playerId().value());
    assertEquals("player1", result.username());
    assertEquals("Player One", result.displayName());
    assertEquals(PlayerStatus.ACTIVE, result.status());
  }

  @Test
  void shouldCreatePlayerWithCodeOnly() {
    InMemoryOrganizationRepository orgRepo = new InMemoryOrganizationRepository();
    orgRepo.save(MERCHANT_A);

    InMemoryPlayerRepository playerRepo = new InMemoryPlayerRepository();

    CreatePlayerUseCase useCase = new CreatePlayerUseCase(
        playerRepo, orgRepo, () -> GENERATED_ID, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository()
    );

    CreatePlayerResult result = useCase.execute(new CreatePlayerCommand(
        null, "PLY001", "Player One", MERCHANT_A_ID, null, PLATFORM_ADMIN
    ));

    assertNotNull(result);
    assertEquals("PLY001", result.code());
  }

  @Test
  void shouldRejectWhenActorLacksPermission() {
    InMemoryOrganizationRepository orgRepo = new InMemoryOrganizationRepository();
    orgRepo.save(MERCHANT_A);

    InMemoryPlayerRepository playerRepo = new InMemoryPlayerRepository();

    CreatePlayerUseCase useCase = new CreatePlayerUseCase(
        playerRepo, orgRepo, () -> GENERATED_ID, new PermissionChecker(new NoPermissionsProvider()), new NoOpAuditEventRepository()
    );

    assertThrows(AccessDeniedException.class, () ->
        useCase.execute(new CreatePlayerCommand(
            "player1", null, "Player One", MERCHANT_A_ID, null, MERCHANT_ADMIN
        ))
    );
  }

  @Test
  void shouldRejectInvalidParentAgentOrganization() {
    InMemoryOrganizationRepository orgRepo = new InMemoryOrganizationRepository();
    orgRepo.save(MERCHANT_A);

    InMemoryPlayerRepository playerRepo = new InMemoryPlayerRepository();

    CreatePlayerUseCase useCase = new CreatePlayerUseCase(
        playerRepo, orgRepo, () -> GENERATED_ID, new PermissionChecker(new AllPermissionsProvider()), new NoOpAuditEventRepository()
    );

    assertThrows(IllegalArgumentException.class, () ->
        useCase.execute(new CreatePlayerCommand(
            "player1", null, "Player One", MERCHANT_A_ID, MERCHANT_A_ID, PLATFORM_ADMIN
        ))
    );
  }

  private static final class AllPermissionsProvider implements RolePermissionProvider {
    @Override
    public Set<Permission> getPermissions(MembershipRole role, OrganizationType organizationType) {
      return Set.of(Permission.values());
    }
  }

  private static final class NoPermissionsProvider implements RolePermissionProvider {
    @Override
    public Set<Permission> getPermissions(MembershipRole role, OrganizationType organizationType) {
      return Set.of();
    }
  }

  private static final class InMemoryPlayerRepository implements PlayerRepository {
    private final Map<UUID, Player> storage = new HashMap<>();

    @Override
    public Optional<Player> findById(PlayerId id) {
      return Optional.ofNullable(storage.get(id.value()));
    }

    @Override
    public List<Player> findByOrganizationId(OrganizationId organizationId) {
      return storage.values().stream()
          .filter(p -> p.registeredOrganizationId().equals(organizationId))
          .toList();
    }

    @Override
    public Player save(Player player) {
      storage.put(player.id().value(), player);
      return player;
    }
  }

  private static final class InMemoryOrganizationRepository implements OrganizationRepository {
    private final Map<UUID, Organization> storage = new HashMap<>();

    @Override
    public Optional<Organization> findById(OrganizationId id) {
      return Optional.ofNullable(storage.get(id.value()));
    }

    @Override
    public Optional<Organization> findPlatform() {
      return storage.values().stream().filter(o -> o.type() == OrganizationType.PLATFORM).findFirst();
    }

    @Override
    public List<Organization> findAll() {
      return new ArrayList<>(storage.values());
    }

    @Override
    public List<Organization> findByIdIncludingDescendants(OrganizationId id) {
      return new ArrayList<>();
    }

    @Override
    public boolean existsByCode(OrganizationCode code) {
      return false;
    }

    @Override
    public boolean isEqualOrDescendant(OrganizationId ancestorId, OrganizationId targetId) {
      if (ancestorId.equals(targetId)) return true;
      Organization current = storage.get(targetId.value());
      while (current != null && current.parentId() != null) {
        if (current.parentId().equals(ancestorId)) return true;
        current = storage.get(current.parentId().value());
      }
      return false;
    }

    @Override
    public Organization save(Organization organization) {
      storage.put(organization.id().value(), organization);
      return organization;
    }
  }
}
