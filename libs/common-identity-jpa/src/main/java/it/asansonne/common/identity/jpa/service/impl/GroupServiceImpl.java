package it.asansonne.common.identity.jpa.service.impl;

import static it.asansonne.common.identity.jpa.enums.ErrorMessage.GROUP_NOT_FOUND;

import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.identity.dto.request.FilterGroup;
import it.asansonne.common.identity.jpa.model.GroupModel;
import it.asansonne.common.identity.jpa.repository.GroupRepository;
import it.asansonne.common.identity.jpa.repository.specification.GroupSpecifications;
import it.asansonne.common.identity.jpa.service.GroupService;
import java.security.Principal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GroupServiceImpl implements GroupService {
  private final GroupRepository repository;
  private final GroupSpecifications specifications;

  @Override
  public GroupModel findByRole(Principal principal, String role) {
    return repository.findByRole(role)
        .orElseThrow(() -> new NotFoundException(GROUP_NOT_FOUND.getCode(), role));
  }

  @Override
  public GroupModel findByPath(Principal principal, String path) {
    return repository.findByPath(path)
        .orElseThrow(() -> new NotFoundException(GROUP_NOT_FOUND.getCode(), path));
  }

  @Override
  public GroupModel findByDescription(Principal principal, String description) {
    return repository.findByDescription(description)
        .orElseThrow(() -> new NotFoundException(GROUP_NOT_FOUND.getCode(), description));
  }

  @Override
  public GroupModel findByUuid(Principal principal, UUID uuid) {
    return repository.findByUuid(uuid)
        .orElseThrow(() -> new NotFoundException(GROUP_NOT_FOUND.getCode(), uuid.toString()));
  }

  @Override
  public Page<GroupModel> findByIsActive(Principal principal, Boolean isActive,
      Pageable pageable) {
    return repository.findByIsActive(isActive, pageable);
  }

  @Override
  public Page<GroupModel> findAll(Principal principal, FilterGroup filter, Pageable pageable) {
    return repository.findAll(specifications.withFilter(filter), pageable);
  }

  /**
   * Saves and flushes, so constraint errors surface while Keycloak can still be compensated.
   */
  @Override
  public GroupModel create(Principal principal, GroupModel model) {
    return repository.saveAndFlush(model);
  }

  @Override
  public GroupModel update(Principal principal, GroupModel model) {
    requireExisting(model);
    return repository.saveAndFlush(model);
  }

  /**
   * Deletes and flushes, so constraint errors surface before the call to Keycloak.
   */
  @Override
  public Boolean deleteByUuid(Principal principal, GroupModel model) {
    requireExisting(model);
    repository.delete(model);
    repository.flush();
    return true;
  }

  @Override
  public boolean hasUsers(GroupModel model) {
    return repository.existsByUuidAndUsersIsNotEmpty(model.getUuid());
  }

  private void requireExisting(GroupModel model) {
    if (!repository.existsByUuid(model.getUuid())) {
      throw new NotFoundException(GROUP_NOT_FOUND.getCode(), model.getUuid().toString());
    }
  }
}
