package it.asansonne.common.graphql.jpa.kc.csr.component.impl;

import static it.asansonne.common.graphql.jpa.kc.enums.ErrorMessage.DATA_INTEGRITY;
import static it.asansonne.common.graphql.jpa.kc.enums.ErrorMessage.GROUP_NOT_EMPTY;
import static it.asansonne.common.graphql.jpa.kc.enums.ErrorMessage.GROUP_ROLE_DUPLICATE;
import static it.asansonne.common.graphql.jpa.kc.enums.ErrorMessage.KEYCLOAK_DELETE_GROUP_ERROR;

import it.asansonne.common.core.exception.custom.ConflictException;
import it.asansonne.common.core.exception.custom.DataIntegrityException;
import it.asansonne.common.graphql.dto.page.OutputPage;
import it.asansonne.common.graphql.jpa.kc.csr.component.GroupComponent;
import it.asansonne.common.graphql.jpa.kc.csr.service.GroupService;
import it.asansonne.common.graphql.jpa.kc.model.GroupModel;
import it.asansonne.common.keycloak.component.KcComponent;
import it.asansonne.common.keycloak.dto.input.CreateKcGroup;
import it.asansonne.common.keycloak.dto.input.UpdateKcGroup;
import it.asansonne.common.keycloak.dto.output.KcGroup;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import it.asansonne.common.identity.dto.request.CreateGroup;
import it.asansonne.common.identity.dto.request.FilterGroup;
import it.asansonne.common.identity.dto.request.UpdateGroup;
import it.asansonne.common.identity.dto.response.Group;
import it.asansonne.common.graphql.jpa.kc.mapper.GroupMapper;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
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

  private final GroupMapper mapper;
  private final GroupService service;
  private final KcComponent kcComponent;

  @Override
  public Group findByRole(String name) {
    log.debug("Searching for group with role {}", name);
    return mapper.toDto(service.findByRole(name));
  }

  /**
   * Creates the group on Keycloak first (it assigns the uuid), then saves it in the database.
   * If the database fails, the Keycloak group is removed and the error rethrown.
   */
  @Override
  public Group create(Principal principal, CreateGroup input) {
    KcGroup kcGroup = kcComponent.createKcGroup(CreateKcGroup.builder()
        .name(input.role())
        .parentId(input.parentId())
        .attributes(Map.of(
            KcGroup.DESCRIPTION,
            List.of(input.description() == null ? "" : input.description())
        )).build()
    );
    UUID groupUuid = kcGroup.id();
    String groupName = kcGroup.name();
    try {
      return mapper.toDto(service.create(principal, GroupModel.builder()
          .role(groupName)
          .path(kcGroup.path())
          .description(kcGroup.getDescription())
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
  public OutputPage<Group> findByIsActive(Principal principal, Boolean isActive,
                                          Pageable pageable) {
    return mapper.toPage(service.findByIsActive(principal, isActive, pageable));
  }

  @Override
  public OutputPage<Group> findAll(Principal principal, FilterGroup filter, Pageable pageable) {
    return mapper.toPage(service.findAll(principal, filter, pageable));
  }

  /**
   * Updates the group description: database first, Keycloak last, in one database
   * transaction. If Keycloak fails, the exception rolls back the database update.
   */
  @Override
  @Transactional
  public Group updateByUuid(Principal principal, UUID uuid, UpdateGroup input) {
    GroupModel model = service.findByUuid(principal, uuid);
    if (input.description() == null) {
      return mapper.toDto(service.update(principal, model));
    }
    model.setDescription(input.description());
    Group group = mapper.toDto(service.update(principal, model));
    kcComponent.updateKcGroup(uuid, UpdateKcGroup.builder()
        .attributes(Map.of(KcGroup.DESCRIPTION, List.of(input.description())))
        .build());
    return group;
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
    return DATA_INTEGRITY.getCode();
  }
}
