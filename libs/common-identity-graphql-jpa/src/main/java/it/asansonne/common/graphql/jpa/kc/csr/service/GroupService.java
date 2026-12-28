package it.asansonne.common.graphql.jpa.kc.csr.service;

import it.asansonne.common.jpa.service.CrudService;
import it.asansonne.common.identity.dto.request.FilterGroup;
import it.asansonne.common.graphql.jpa.kc.model.GroupModel;

/**
 * The interface Business user component.
 */
public interface GroupService extends CrudService<GroupModel, FilterGroup> {

  /**
   * Group by name group.
   *
   * @param name the name
   * @return the group
   */
  GroupModel findByRole(String name);

  /**
   * Tells whether the group has at least one user.
   *
   * @param model the group
   * @return true if the group has users
   */
  boolean hasUsers(GroupModel model);

}
