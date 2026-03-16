package com.platform.tail.core.membership.outport;

import com.platform.tail.core.membership.domain.Membership;
import com.platform.tail.core.user.domain.UserId;

import java.util.List;

public interface MembershipRepository {
  List<Membership> findByUserId(UserId userId);

  Membership save(Membership membership);
}
