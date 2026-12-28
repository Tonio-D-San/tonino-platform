package it.asansonne.common.graphql.jpa.kc.csr.component.impl;

import it.asansonne.common.graphql.dto.page.OutputPage;
import it.asansonne.common.graphql.jpa.kc.csr.component.UserComponent;
import it.asansonne.common.graphql.jpa.kc.mapper.UserMapper;
import it.asansonne.common.identity.dto.request.CreateUser;
import it.asansonne.common.identity.dto.request.FilterUser;
import it.asansonne.common.identity.dto.request.UpdateUser;
import it.asansonne.common.identity.dto.response.User;
import it.asansonne.common.identity.jpa.component.UserManager;
import it.asansonne.common.identity.jpa.service.UserService;
import java.security.Principal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * GraphQL side of users: reads through the service, changes through the manager, which keeps
 * the database and Keycloak in step.
 */
@Component
@RequiredArgsConstructor
public class UserComponentImpl implements UserComponent {
  private final UserService service;
  private final UserMapper mapper;
  private final UserManager manager;

  @Override
  public User userByEmail(Principal principal, String email) {
    return mapper.toDto(service.findByEmail(principal, email));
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

  @Override
  public User create(Principal principal, CreateUser input) {
    return mapper.toDto(manager.create(principal, input));
  }

  /**
   * Maps the updated user inside the transaction, so its group can still be loaded.
   */
  @Override
  @Transactional
  public User updateByUuid(Principal principal, UUID uuid, UpdateUser input) {
    return mapper.toDto(manager.updateByUuid(principal, uuid, input));
  }

  @Override
  public Boolean deleteByUuid(Principal principal, UUID uuid) {
    return manager.deleteByUuid(principal, uuid);
  }
}
