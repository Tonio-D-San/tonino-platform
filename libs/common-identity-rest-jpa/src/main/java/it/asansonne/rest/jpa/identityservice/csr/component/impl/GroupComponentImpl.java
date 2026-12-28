package it.asansonne.rest.jpa.identityservice.csr.component.impl;

import static it.asansonne.rest.jpa.identityservice.enums.ErrorMessage.GROUP_DATA_INTEGRITY;
import static it.asansonne.rest.jpa.identityservice.enums.ErrorMessage.GROUP_NOT_EMPTY;
import static it.asansonne.rest.jpa.identityservice.enums.ErrorMessage.GROUP_ROLE_DUPLICATE;
import static it.asansonne.rest.jpa.identityservice.enums.ErrorMessage.KEYCLOAK_DELETE_GROUP_ERROR;

import it.asansonne.common.core.exception.custom.ConflictException;
import it.asansonne.common.core.exception.custom.DataIntegrityException;
import it.asansonne.common.keycloak.component.KcComponent;
import it.asansonne.common.keycloak.dto.input.CreateKcGroup;
import it.asansonne.common.keycloak.dto.input.UpdateKcGroup;
import it.asansonne.common.keycloak.dto.output.KcGroup;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import it.asansonne.common.identity.dto.request.CreateGroup;
import it.asansonne.common.identity.dto.request.FilterGroup;
import it.asansonne.common.identity.dto.request.UpdateGroup;
import it.asansonne.common.identity.dto.response.Group;
import it.asansonne.rest.jpa.identityservice.csr.component.GroupComponent;
import it.asansonne.rest.jpa.identityservice.csr.service.GroupService;
import it.asansonne.rest.jpa.identityservice.mapper.GroupMapper;
import it.asansonne.rest.jpa.identityservice.model.GroupModel;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The type Group component.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GroupComponentImpl implements GroupComponent {

  private final GroupService service;
  private final GroupMapper mapper;
  private final KcComponent kcComponent;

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

  @Override
  public Group findByUuid(Principal principal, UUID uuid) {
    return mapper.toDto(service.findByUuid(principal, uuid));
  }

  @Override
  public Page<Group> findByIsActive(Principal principal, Pageable pageable, Boolean isActive) {
    return mapper.toDto(service.findByIsActive(principal, isActive, pageable));
  }

  @Override
  public Page<Group> findAll(Principal principal, FilterGroup filter, Pageable pageable) {
    return mapper.toDto(service.findAll(principal, filter, pageable));
  }

  /**
   * Updates the group description: database first, Keycloak last, in one database
   * transaction. If Keycloak fails, the exception rolls back the database update.
   */
  @Override
  @Transactional
  public Group updateByUuid(Principal principal, UUID uuid, UpdateGroup update) {
    GroupModel model = service.findByUuid(principal, uuid);
    if (update.description() == null) {
      return mapper.toDto(service.update(principal, model));
    }
    model.setDescription(update.description());
    Group group = mapper.toDto(service.update(principal, model));
    kcComponent.updateKcGroup(uuid, UpdateKcGroup.builder()
        .attributes(Map.of(KcGroup.DESCRIPTION, List.of(update.description())))
        .build());
    return group;
  }

  @Override
  public Group create(Principal principal, CreateGroup request) {
    KcGroup kcGroup = kcComponent.createKcGroup(CreateKcGroup.builder()
        .name(request.role())
        .parentId(request.parentId())
        .attributes(Map.of(
            KcGroup.DESCRIPTION,
            List.of(request.description() == null ? "" : request.description())
        )).build()
    );
    UUID groupUuid = kcGroup.id();
    String groupName = kcGroup.name();
    try {
      return mapper.toDto(service.create(principal, GroupModel.builder()
          .role(groupName)
          .path(kcGroup.path())
          .description(kcGroup.getDescription())
          .users(null)
          .uuid(groupUuid)
          .build())
      );
    } catch (RuntimeException e) {
      log.error("Errore durante la creazione del gruppo {}", groupName, e);
      RuntimeException error = e instanceof DataIntegrityViolationException integrityError
          ? new DataIntegrityException(resolveGroupIntegrityError(integrityError), groupName)
          : e;
      removeKeycloakGroup(groupUuid, error);
      throw error;
    }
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
    if (message == null) {
      return GROUP_DATA_INTEGRITY.getCode();
    }
    if (message.contains("role")) {
      return GROUP_ROLE_DUPLICATE.getCode();
    }
    return GROUP_DATA_INTEGRITY.getCode();
  }

}
