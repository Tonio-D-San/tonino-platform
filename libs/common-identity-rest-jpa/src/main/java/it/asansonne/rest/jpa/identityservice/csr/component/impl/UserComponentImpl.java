package it.asansonne.rest.jpa.identityservice.csr.component.impl;

import static it.asansonne.rest.jpa.identityservice.enums.ErrorMessage.EMAIL_DUPLICATE;
import static it.asansonne.rest.jpa.identityservice.enums.ErrorMessage.KEYCLOAK_DELETE_USER_ERROR;
import static it.asansonne.rest.jpa.identityservice.enums.ErrorMessage.USER_DATA_INTEGRITY;
import static it.asansonne.rest.jpa.identityservice.enums.ErrorMessage.USER_PHONE_REQUIRED;

import it.asansonne.common.core.exception.custom.DataIntegrityException;
import it.asansonne.common.keycloak.component.KcComponent;
import it.asansonne.common.keycloak.dto.input.CreateKcUser;
import it.asansonne.common.keycloak.dto.input.UpdateKcUser;
import it.asansonne.common.keycloak.dto.output.KcUser;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import it.asansonne.common.identity.dto.request.CreateUser;
import it.asansonne.common.identity.dto.request.FilterUser;
import it.asansonne.common.identity.dto.request.UpdateUser;
import it.asansonne.common.identity.dto.response.User;
import it.asansonne.rest.jpa.identityservice.csr.component.UserComponent;
import it.asansonne.rest.jpa.identityservice.csr.service.GroupService;
import it.asansonne.rest.jpa.identityservice.csr.service.UserService;
import it.asansonne.rest.jpa.identityservice.mapper.UserMapper;
import it.asansonne.rest.jpa.identityservice.model.GroupModel;
import it.asansonne.rest.jpa.identityservice.model.UserModel;
import java.security.Principal;
import java.util.Objects;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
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
  public User me(Principal principal) {
    return mapper.toDto(service.me(principal));
  }

  @Override
  public User findByName(Principal principal, String name) {
    return mapper.toDto(service.findByName(principal, name));
  }

  @Override
  public User findBySurname(Principal principal, String surname) {
    return mapper.toDto(service.findBySurname(principal, surname));
  }

  @Override
  public User findByEmail(Principal principal, String email) {
    return mapper.toDto(service.findByEmail(principal, email));
  }

  @Override
  public User findByUuid(Principal principal, UUID uuid) {
    return mapper.toDto(this.findModelByUuid(principal, uuid));
  }

  @Override
  public Page<User> findByIsActive(Principal principal, Pageable pageable, Boolean isActive) {
    return mapper.toDto(service.findByIsActive(principal, isActive, pageable));
  }

  @Override
  public Page<User> findAll(Principal principal, FilterUser filter, Pageable pageable) {
    return mapper.toDto(service.findAll(principal, filter, pageable));
  }

  /**
   * Creates the user on Keycloak, in the group of the requested role, then in the database.
   * Any database error removes the user just created on Keycloak.
   */
  @Override
  public User create(Principal principal, CreateUser request) {
    GroupModel group = groupService.findByRole(principal, request.role());
    KcUser kcUser = kcComponent.createKcUser(CreateKcUser.builder()
        .name(request.name())
        .surname(request.surname())
        .email(request.email())
        .passwordTemp(request.pswTemp())
        .groupUuid(group.getUuid())
        .build());
    UUID userUuid = kcUser.id();
    String userEmail = kcUser.email();
    try {
      return mapper.toDto(service.create(principal, UserModel.builder()
          .name(kcUser.firstName())
          .surname(kcUser.lastName())
          .email(userEmail)
          .phoneNumber(request.phoneNumber())
          .group(group)
          .uuid(userUuid)
          .build()));
    } catch (RuntimeException e) {
      log.error("Errore durante la creazione dell'utente {}", userEmail, e);
      RuntimeException error = toUserError(e, userEmail);
      removeKeycloakUser(userUuid, error);
      throw error;
    }
  }

  /**
   * Updates email and phone number of an existing user: database first, Keycloak last, in
   * one database transaction. Keycloak is called only when the email changes, since it does
   * not hold the phone number; if it fails, the exception rolls back the database update.
   */
  @Override
  @Transactional
  public User updateByUuid(Principal principal, UUID uuid, UpdateUser update) {
    UserModel model = this.findModelByUuid(principal, uuid);
    boolean emailChanged = update.email() != null
        && !Objects.equals(update.email(), model.getEmail());
    if (update.email() != null) {
      model.setEmail(update.email());
    }
    if (update.phoneNumber() != null) {
      model.setPhoneNumber(update.phoneNumber());
    }
    User user;
    try {
      user = mapper.toDto(service.update(principal, model));
    } catch (DataIntegrityViolationException e) {
      throw toUserError(e, model.getEmail());
    }
    if (emailChanged) {
      kcComponent.updateKcUser(uuid, UpdateKcUser.builder().email(update.email()).build());
    }
    return user;
  }

  /**
   * Deletes the user: database first, Keycloak last, in one database transaction.
   * If Keycloak fails, the exception rolls back the database deletion.
   */
  @Override
  @Transactional
  public Boolean deleteByUuid(Principal principal, UUID uuid) {
    service.deleteByUuid(principal, this.findModelByUuid(principal, uuid));
    if (!Boolean.TRUE.equals(kcComponent.deleteKcUser(uuid))) {
      throw new KeycloakCallException(KEYCLOAK_DELETE_USER_ERROR.getCode(), uuid);
    }
    return true;
  }

  private UserModel findModelByUuid(Principal principal, UUID uuid) {
    return service.findByUuid(principal, uuid);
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
      return USER_DATA_INTEGRITY.getCode();
    }
    if (message.contains("phone_number")) {
      return USER_PHONE_REQUIRED.getCode();
    }
    if (message.contains("email")) {
      return EMAIL_DUPLICATE.getCode();
    }
    return USER_DATA_INTEGRITY.getCode();
  }
}
