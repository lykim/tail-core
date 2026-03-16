package com.platform.tail.core.organization.outport;

import com.platform.tail.core.organization.domain.Organization;
import com.platform.tail.core.organization.domain.OrganizationCode;
import com.platform.tail.core.organization.domain.OrganizationId;

import java.util.List;
import java.util.Optional;

public interface OrganizationRepository {
  Optional<Organization> findById(OrganizationId id);

  Optional<Organization> findPlatform();

  List<Organization> findAll();

  List<Organization> findByIdIncludingDescendants(OrganizationId id);

  boolean existsByCode(OrganizationCode code);

  boolean isEqualOrDescendant(OrganizationId ancestorId, OrganizationId targetId);

  Organization save(Organization organization);
}
