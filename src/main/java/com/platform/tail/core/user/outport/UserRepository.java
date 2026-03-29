package com.platform.tail.core.user.outport;

import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.user.domain.User;
import com.platform.tail.core.user.domain.Username;

import java.util.List;
import java.util.Optional;

public interface UserRepository {
  Optional<User> findByUsername(Username username);

  boolean existsByUsername(Username username);

  User save(User user);

  List<User> searchByUsernamePrefix(String usernamePrefix, int limit);

  List<User> searchByUsernameInOrganizations(String usernamePrefix, List<OrganizationId> organizationIds, int limit);
}
