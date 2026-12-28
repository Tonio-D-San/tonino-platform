package it.asansonne.common.graphql.jpa.kc.csr.service;

import it.asansonne.common.identity.dto.request.FilterUser;
import it.asansonne.common.identity.jpa.model.UserModel;
import it.asansonne.common.jpa.service.CrudService;
import java.security.Principal;

/**
 * The interface User service.
 */
public interface UserService extends CrudService<UserModel, FilterUser> {

  UserModel userByEmail(Principal principal, String email);

}
