package it.asansonne.common.graphql.jpa.kc.csr.component.impl;

import static it.asansonne.common.graphql.jpa.kc.enums.ErrorMessage.DATA_INTEGRITY;
import static it.asansonne.common.graphql.jpa.kc.enums.ErrorMessage.EMAIL_DUPLICATE;
import static it.asansonne.common.graphql.jpa.kc.enums.ErrorMessage.KEYCLOAK_DELETE_USER_ERROR;
import static it.asansonne.common.graphql.jpa.kc.enums.ErrorMessage.USER_PHONE_REQUIRED;

import it.asansonne.common.core.exception.custom.DataIntegrityException;
import it.asansonne.common.graphql.dto.page.OutputPage;
import it.asansonne.common.graphql.jpa.kc.csr.component.UserComponent;
import it.asansonne.common.graphql.jpa.kc.csr.service.GroupService;
import it.asansonne.common.graphql.jpa.kc.csr.service.UserService;
import it.asansonne.common.graphql.jpa.kc.mapper.UserMapper;
import it.asansonne.common.graphql.jpa.kc.model.GroupModel;
import it.asansonne.common.graphql.jpa.kc.model.UserModel;
import it.asansonne.common.keycloak.component.KcComponent;
import it.asansonne.common.keycloak.dto.input.CreateKcUser;
import it.asansonne.common.keycloak.dto.input.UpdateKcUser;
import it.asansonne.common.keycloak.dto.output.KcUser;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import it.asansonne.common.identity.dto.request.CreateUser;
import it.asansonne.common.identity.dto.request.FilterUser;
import it.asansonne.common.identity.dto.request.UpdateUser;
import it.asansonne.common.identity.dto.response.User;
import java.security.Principal;
import java.util.Objects;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The type Business user component.
 */
@Slf4j
@Component
@AllArgsConstructor
public class UserComponentImpl implements UserComponent {
  private final UserService service;
  private final UserMapper mapper;
  private final KcComponent kcComponent;
  private final GroupService groupService;

  @Override
  public User userByEmail(Principal principal, String email) {
    return mapper.toDto(service.userByEmail(principal, email));
  }

  /**
   * Creates the user on Keycloak, in the group of the requested role, then in the database.
   * Any database error removes the user just created on Keycloak.
   */
  @Override
  public User create(Principal principal, CreateUser input) {
    GroupModel group = groupService.findByRole(input.role());
    KcUser kcUser = kcComponent.createKcUser(
        CreateKcUser.builder()
            .name(input.name())
            .surname(input.surname())
            .email(input.email())
            .passwordTemp(input.pswTemp())
            .groupUuid(group.getUuid())
            .build()
    );
    try {
      return mapper.toDto(service.create(principal, UserModel.builder()
          .name(kcUser.firstName())
          .surname(kcUser.lastName())
          .email(kcUser.email())
          .phoneNumber(input.phoneNumber())
          .group(group)
          .uuid(kcUser.id())
          .build()));
    } catch (RuntimeException e) {
      log.error("Errore durante la creazione dell'utente {}", kcUser.email(), e);
      RuntimeException error = toUserError(e, kcUser.email());
      removeKeycloakUser(kcUser.id(), error);
      throw error;
    }
  }

  /**
   * Deletes the user: database first, Keycloak last, in one database transaction.
   * If Keycloak fails, the exception rolls back the database deletion.
   */
  @Override
  @Transactional
  public Boolean deleteByUuid(Principal principal, UUID uuid) {
    service.deleteByUuid(principal, service.findByUuid(principal, uuid));
    if (!Boolean.TRUE.equals(kcComponent.deleteKcUser(uuid))) {
      throw new KeycloakCallException(KEYCLOAK_DELETE_USER_ERROR.getCode(), uuid);
    }
    return true;
  }

  @Override
  public User findByUuid(Principal principal, UUID uuid) {
    return mapper.toDto(service.findByUuid(principal, uuid));
  }

  @Override
  public OutputPage<User> findByIsActive(Principal principal, Boolean isActive, Pageable pageable) {
    return mapper.toPage(service.findByIsActive(principal, isActive, pageable));
  }

  @Override
  public OutputPage<User> findAll(Principal principal, FilterUser filter, Pageable pageable) {
    return mapper.toPage(service.findAll(principal, filter, pageable));
  }

  /**
   * Updates email and phone number of an existing user: database first, Keycloak last, in
   * one database transaction. Keycloak is called only when the email changes, since it does
   * not hold the phone number; if it fails, the exception rolls back the database update.
   */
  @Override
  @Transactional
  public User updateByUuid(Principal principal, UUID uuid, UpdateUser input) {
    UserModel model = service.findByUuid(principal, uuid);
    boolean emailChanged = input.email() != null
        && !Objects.equals(input.email(), model.getEmail());
    if (input.email() != null) {
      model.setEmail(input.email());
    }
    if (input.phoneNumber() != null) {
      model.setPhoneNumber(input.phoneNumber());
    }
    User user;
    try {
      user = mapper.toDto(service.update(principal, model));
    } catch (DataIntegrityViolationException e) {
      throw toUserError(e, model.getEmail());
    }
    if (emailChanged) {
      kcComponent.updateKcUser(uuid, UpdateKcUser.builder().email(input.email()).build());
    }
    return user;
  }

  /**
   * Compensates a failed creation by removing the user just created on Keycloak.
   * If the removal fails too, the user stays orphaned on Keycloak: it is logged and
   * attached to the original error, which is the one rethrown.
   */
  private void removeKeycloakUser(UUID userUuid, RuntimeException originalError) {
    try {
      kcComponent.deleteKcUser(userUuid);
    } catch (RuntimeException compensationError) {
      log.error("Utente {} rimasto orfano su Keycloak: rimozione non riuscita", userUuid,
          compensationError);
      originalError.addSuppressed(compensationError);
    }
  }

  private RuntimeException toUserError(RuntimeException exception, String email) {
    if (exception instanceof DataIntegrityViolationException integrityError) {
      return new DataIntegrityException(resolveUserIntegrityError(integrityError), email);
    }
    return exception;
  }

  private String resolveUserIntegrityError(DataIntegrityViolationException exception) {
    String message = exception.getMostSpecificCause().getMessage();
    if (message == null) {
      return DATA_INTEGRITY.getCode();
    }
    if (message.contains("phone_number")) {
      return USER_PHONE_REQUIRED.getCode();
    }
    if (message.contains("email")) {
      return EMAIL_DUPLICATE.getCode();
    }
    return DATA_INTEGRITY.getCode();
  }
}
