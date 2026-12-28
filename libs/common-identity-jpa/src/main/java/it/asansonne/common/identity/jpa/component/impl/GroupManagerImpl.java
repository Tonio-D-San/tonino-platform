package it.asansonne.common.identity.jpa.component.impl;

import static it.asansonne.common.identity.jpa.enums.ErrorMessage.GROUP_DATA_INTEGRITY;
import static it.asansonne.common.identity.jpa.enums.ErrorMessage.GROUP_NOT_EMPTY;
import static it.asansonne.common.identity.jpa.enums.ErrorMessage.GROUP_ROLE_DUPLICATE;
import static it.asansonne.common.identity.jpa.enums.ErrorMessage.KEYCLOAK_DELETE_GROUP_ERROR;

import it.asansonne.common.core.exception.custom.ConflictException;
import it.asansonne.common.core.exception.custom.DataIntegrityException;
import it.asansonne.common.identity.dto.request.CreateGroup;
import it.asansonne.common.identity.dto.request.UpdateGroup;
import it.asansonne.common.identity.jpa.component.GroupManager;
import it.asansonne.common.identity.jpa.model.GroupModel;
import it.asansonne.common.identity.jpa.service.GroupService;
import it.asansonne.common.keycloak.component.KcComponent;
import it.asansonne.common.keycloak.dto.input.CreateKcGroup;
import it.asansonne.common.keycloak.dto.input.UpdateKcGroup;
import it.asansonne.common.keycloak.dto.output.KcGroup;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class GroupManagerImpl implements GroupManager {
  private final GroupService service;
  private final KcComponent kcComponent;

  /**
   * Creates the group on Keycloak first (it assigns the uuid), then saves it in the database.
   * If the database fails, the Keycloak group is removed and the error rethrown.
   */
  @Override
  public GroupModel create(Principal principal, CreateGroup input) {
    KcGroup kcGroup = kcComponent.createKcGroup(CreateKcGroup.builder()
        .name(input.role())
        .parentId(input.parentId())
        .attributes(Map.of(
            KcGroup.DESCRIPTION,
            List.of(input.description() == null ? "" : input.description())
        )).build());
    try {
      return service.create(principal, GroupModel.builder()
          .role(kcGroup.name())
          .path(kcGroup.path())
          .description(kcGroup.getDescription())
          .uuid(kcGroup.id())
          .build());
    } catch (RuntimeException e) {
      log.error("Errore durante la creazione del gruppo {}", kcGroup.name(), e);
      RuntimeException error = e instanceof DataIntegrityViolationException integrityError
          ? new DataIntegrityException(resolveGroupIntegrityError(integrityError), kcGroup.name())
          : e;
      removeKeycloakGroup(kcGroup.id(), error);
      throw error;
    }
  }

  /**
   * Updates the group description: database first, Keycloak last, in one database
   * transaction. If Keycloak fails, the exception rolls back the database update.
   */
  @Override
  @Transactional
  public GroupModel updateByUuid(Principal principal, UUID uuid, UpdateGroup input) {
    GroupModel model = service.findByUuid(principal, uuid);
    if (input.description() == null) {
      return service.update(principal, model);
    }
    model.setDescription(input.description());
    GroupModel updated = service.update(principal, model);
    kcComponent.updateKcGroup(uuid, UpdateKcGroup.builder()
        .attributes(Map.of(KcGroup.DESCRIPTION, List.of(input.description())))
        .build());
    return updated;
  }

  /**
   * Deletes an empty group: database first, Keycloak last, in one database transaction.
   * If Keycloak fails, the exception rolls back the database deletion.
   */
  @Override
  @Transactional
  public Boolean deleteByUuid(Principal principal, UUID uuid) {
    GroupModel model = service.findByUuid(principal, uuid);
    if (service.hasUsers(model)) {
      throw new ConflictException(GROUP_NOT_EMPTY.getCode(), model.getRole());
    }
    service.deleteByUuid(principal, model);
    if (!Boolean.TRUE.equals(kcComponent.deleteKcGroup(uuid))) {
      throw new KeycloakCallException(KEYCLOAK_DELETE_GROUP_ERROR.getCode(), uuid);
    }
    return true;
  }

  /**
   * Compensates a failed creation by removing the group just created on Keycloak.
   * If the removal fails too, the group stays orphaned on Keycloak: it is logged and
   * attached to the original error, which is the one rethrown.
   */
  private void removeKeycloakGroup(UUID groupUuid, RuntimeException originalError) {
    try {
      kcComponent.deleteKcGroup(groupUuid);
    } catch (RuntimeException compensationError) {
      log.error("Gruppo {} rimasto orfano su Keycloak: rimozione non riuscita", groupUuid,
          compensationError);
      originalError.addSuppressed(compensationError);
    }
  }

  private String resolveGroupIntegrityError(DataIntegrityViolationException exception) {
    String message = exception.getMostSpecificCause().getMessage();
    if (message != null && message.contains("role")) {
      return GROUP_ROLE_DUPLICATE.getCode();
    }
    return GROUP_DATA_INTEGRITY.getCode();
  }
}
