package it.asansonne.rest.jpa.identityservice.csr.component.impl;

import it.asansonne.common.identity.dto.request.CreateUser;
import it.asansonne.common.identity.dto.request.FilterUser;
import it.asansonne.common.identity.dto.request.UpdateUser;
import it.asansonne.common.identity.dto.response.User;
import it.asansonne.common.identity.jpa.component.UserManager;
import it.asansonne.common.identity.jpa.service.UserService;
import it.asansonne.rest.jpa.identityservice.csr.component.UserComponent;
import it.asansonne.rest.jpa.identityservice.mapper.UserMapper;
import java.security.Principal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * REST side of users: reads through the service, changes through the manager, which keeps
 * the database and Keycloak in step.
 */
@Component
@RequiredArgsConstructor
public class UserComponentImpl implements UserComponent {
  private final UserService service;
  private final UserMapper mapper;
  private final UserManager manager;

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
    return mapper.toDto(service.findByUuid(principal, uuid));
  }

  @Override
  public Page<User> findByIsActive(Principal principal, Pageable pageable, Boolean isActive) {
    return mapper.toDto(service.findByIsActive(principal, isActive, pageable));
  }

  @Override
  public Page<User> findAll(Principal principal, FilterUser filter, Pageable pageable) {
    return mapper.toDto(service.findAll(principal, filter, pageable));
  }

  @Override
  public User create(Principal principal, CreateUser request) {
    return mapper.toDto(manager.create(principal, request));
  }

  /**
   * Maps the updated user inside the transaction, so its group can still be loaded.
   */
  @Override
  @Transactional
  public User updateByUuid(Principal principal, UUID uuid, UpdateUser update) {
    return mapper.toDto(manager.updateByUuid(principal, uuid, update));
  }

  @Override
  public Boolean deleteByUuid(Principal principal, UUID uuid) {
    return manager.deleteByUuid(principal, uuid);
  }
}
