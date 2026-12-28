package it.asansonne.common.identity.jpa.service.impl;

import static it.asansonne.common.identity.jpa.enums.ErrorMessage.USER_NOT_FOUND;

import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.identity.dto.request.FilterUser;
import it.asansonne.common.identity.jpa.model.UserModel;
import it.asansonne.common.identity.jpa.repository.UserRepository;
import it.asansonne.common.identity.jpa.repository.specification.UserSpecifications;
import it.asansonne.common.identity.jpa.service.UserService;
import java.security.Principal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
  private final UserRepository repository;
  private final UserSpecifications specifications;

  @Override
  public UserModel me(Principal principal) {
    return findByUuid(principal, UUID.fromString(principal.getName()));
  }

  @Override
  public UserModel findByName(Principal principal, String name) {
    return repository.findByName(name)
        .orElseThrow(() -> new NotFoundException(USER_NOT_FOUND.getCode(), name));
  }

  @Override
  public UserModel findBySurname(Principal principal, String surname) {
    return repository.findBySurname(surname)
        .orElseThrow(() -> new NotFoundException(USER_NOT_FOUND.getCode(), surname));
  }

  @Override
  public UserModel findByEmail(Principal principal, String email) {
    return repository.findByEmail(email)
        .orElseThrow(() -> new NotFoundException(USER_NOT_FOUND.getCode(), email));
  }

  @Override
  public UserModel findByUuid(Principal principal, UUID uuid) {
    return repository.findByUuid(uuid)
        .orElseThrow(() -> new NotFoundException(USER_NOT_FOUND.getCode(), uuid.toString()));
  }

  @Override
  public Page<UserModel> findByIsActive(Principal principal, Boolean isActive, Pageable pageable) {
    return repository.findByIsActive(isActive, pageable);
  }

  @Override
  public Page<UserModel> findAll(Principal principal, FilterUser filter, Pageable pageable) {
    return repository.findAll(specifications.withFilter(filter), pageable);
  }

  /**
   * Saves and flushes, so constraint errors surface while Keycloak can still be compensated.
   */
  @Override
  public UserModel create(Principal principal, UserModel model) {
    return repository.saveAndFlush(model);
  }

  @Override
  public UserModel update(Principal principal, UserModel model) {
    if (!repository.existsByUuid(model.getUuid())) {
      throw new NotFoundException(USER_NOT_FOUND.getCode(), model.getUuid().toString());
    }
    return repository.saveAndFlush(model);
  }

  /**
   * Deletes and flushes, so constraint errors surface before the call to Keycloak.
   */
  @Override
  public Boolean deleteByUuid(Principal principal, UserModel model) {
    repository.delete(model);
    repository.flush();
    return true;
  }
}
