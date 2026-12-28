package it.asansonne.common.graphql.jpa.kc.csr.component.impl;

import it.asansonne.common.graphql.dto.page.OutputPage;
import it.asansonne.common.graphql.jpa.kc.csr.component.GroupComponent;
import it.asansonne.common.graphql.jpa.kc.mapper.GroupMapper;
import it.asansonne.common.identity.dto.request.CreateGroup;
import it.asansonne.common.identity.dto.request.FilterGroup;
import it.asansonne.common.identity.dto.request.UpdateGroup;
import it.asansonne.common.identity.dto.response.Group;
import it.asansonne.common.identity.jpa.component.GroupManager;
import it.asansonne.common.identity.jpa.service.GroupService;
import java.security.Principal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * GraphQL side of groups: reads through the service, changes through the manager, which keeps
 * the database and Keycloak in step.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GroupComponentImpl implements GroupComponent {
  private final GroupMapper mapper;
  private final GroupService service;
  private final GroupManager manager;

  @Override
  public Group findByRole(String name) {
    log.debug("Searching for group with role {}", name);
    return mapper.toDto(service.findByRole(null, name));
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

  @Override
  public Group create(Principal principal, CreateGroup input) {
    return mapper.toDto(manager.create(principal, input));
  }

  /**
   * Maps the updated group inside the transaction, so its users can still be loaded.
   */
  @Override
  @Transactional
  public Group updateByUuid(Principal principal, UUID uuid, UpdateGroup input) {
    return mapper.toDto(manager.updateByUuid(principal, uuid, input));
  }

  @Override
  public Boolean deleteByUuid(Principal principal, UUID uuid) {
    return manager.deleteByUuid(principal, uuid);
  }
}
