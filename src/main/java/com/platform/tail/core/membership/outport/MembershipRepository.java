package com.platform.tail.core.membership.outport;

import com.platform.tail.core.membership.domain.Membership;
import com.platform.tail.core.membership.domain.MembershipId;
import com.platform.tail.core.organization.domain.OrganizationId;
import com.platform.tail.core.user.domain.UserId;

import java.util.List;
import java.util.Optional;

public interface MembershipRepository {
  List<Membership> findByUserId(UserId userId);

  Optional<Membership> findById(MembershipId id);

  boolean existsByUserIdAndOrganizationId(UserId userId, OrganizationId organizationId);

  Membership save(Membership membership);

  void deleteByUserId(UserId userId);

  List<UserId> findUserIdsByOrganizationIds(List<OrganizationId> organizationIds);
}
