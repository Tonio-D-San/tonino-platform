package it.asansonne.common.identity.jpa.component;

import it.asansonne.common.identity.dto.request.CreateUser;
import it.asansonne.common.identity.dto.request.UpdateUser;
import it.asansonne.common.identity.jpa.model.UserModel;
import java.security.Principal;
import java.util.UUID;

/**
 * Changes to users kept in step between the database and Keycloak.
 */
public interface UserManager {
  UserModel create(Principal principal, CreateUser input);

  UserModel updateByUuid(Principal principal, UUID uuid, UpdateUser input);

  Boolean deleteByUuid(Principal principal, UUID uuid);
}
