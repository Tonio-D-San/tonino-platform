package it.asansonne.common.identity.jpa.service;

import it.asansonne.common.identity.dto.request.FilterUser;
import it.asansonne.common.identity.jpa.model.UserModel;
import it.asansonne.common.jpa.service.CrudService;
import java.security.Principal;

/**
 * Persistence operations on users.
 */
public interface UserService extends CrudService<UserModel, FilterUser> {
  /**
   * The user whose uuid is the name of the principal.
   *
   * @param principal the authenticated principal
   * @return the user
   */
  UserModel me(Principal principal);

  UserModel findByName(Principal principal, String name);

  UserModel findBySurname(Principal principal, String surname);

  UserModel findByEmail(Principal principal, String email);
}
