package it.asansonne.common.identity.jpa.service;

import it.asansonne.common.identity.dto.request.FilterGroup;
import it.asansonne.common.identity.jpa.model.GroupModel;
import it.asansonne.common.jpa.service.CrudService;
import java.security.Principal;

/**
 * Persistence operations on groups.
 */
public interface GroupService extends CrudService<GroupModel, FilterGroup> {
  GroupModel findByRole(Principal principal, String role);

  GroupModel findByPath(Principal principal, String path);

  GroupModel findByDescription(Principal principal, String description);

  /**
   * Tells whether the group has at least one user.
   *
   * @param model the group
   * @return true if the group has users
   */
  boolean hasUsers(GroupModel model);
}
