package it.asansonne.rest.jpa.identityservice.csr.component.impl;

import it.asansonne.common.identity.dto.request.CreateGroup;
import it.asansonne.common.identity.dto.request.FilterGroup;
import it.asansonne.common.identity.dto.request.UpdateGroup;
import it.asansonne.common.identity.dto.response.Group;
import it.asansonne.common.identity.jpa.component.GroupManager;
import it.asansonne.common.identity.jpa.service.GroupService;
import it.asansonne.rest.jpa.identityservice.csr.component.GroupComponent;
import it.asansonne.rest.jpa.identityservice.mapper.GroupMapper;
import java.security.Principal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * REST side of groups: reads through the service, changes through the manager, which keeps
 * the database and Keycloak in step.
 */
@Component
@RequiredArgsConstructor
public class GroupComponentImpl implements GroupComponent {
  private final GroupService service;
  private final GroupMapper mapper;
  private final GroupManager manager;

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

  @Override
  public Group create(Principal principal, CreateGroup request) {
    return mapper.toDto(manager.create(principal, request));
  }

  /**
   * Maps the updated group inside the transaction, so its users can still be loaded.
   */
  @Override
  @Transactional
  public Group updateByUuid(Principal principal, UUID uuid, UpdateGroup update) {
    return mapper.toDto(manager.updateByUuid(principal, uuid, update));
  }

  @Override
  public Boolean deleteByUuid(Principal principal, UUID uuid) {
    return manager.deleteByUuid(principal, uuid);
  }
}
