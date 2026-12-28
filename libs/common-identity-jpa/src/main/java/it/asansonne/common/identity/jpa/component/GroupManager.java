package it.asansonne.common.identity.jpa.component;

import it.asansonne.common.identity.dto.request.CreateGroup;
import it.asansonne.common.identity.dto.request.UpdateGroup;
import it.asansonne.common.identity.jpa.model.GroupModel;
import java.security.Principal;
import java.util.UUID;

/**
 * Changes to groups kept in step between the database and Keycloak.
 */
public interface GroupManager {
  GroupModel create(Principal principal, CreateGroup input);

  GroupModel updateByUuid(Principal principal, UUID uuid, UpdateGroup input);

  Boolean deleteByUuid(Principal principal, UUID uuid);
}
