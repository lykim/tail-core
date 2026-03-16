package com.platform.tail.core.organization.application.result;

import com.platform.tail.core.organization.domain.Organization;

import java.util.List;
import java.util.Objects;

public record ViewOrganizationHierarchyResult(List<OrganizationNode> nodes) {
  public ViewOrganizationHierarchyResult {
    Objects.requireNonNull(nodes, "nodes");
  }

  public record OrganizationNode(
      Organization organization,
      List<OrganizationNode> children
  ) {
    public OrganizationNode {
      Objects.requireNonNull(organization, "organization");
      Objects.requireNonNull(children, "children");
    }
  }
}
