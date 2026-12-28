package it.asansonne.rest.jpa.identityservice.csr.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.identity.dto.request.FilterUser;
import it.asansonne.rest.jpa.identityservice.csr.repository.UserRepository;
import it.asansonne.rest.jpa.identityservice.csr.repository.specification.UserSpecifications;
import it.asansonne.rest.jpa.identityservice.enums.ErrorMessage;
import it.asansonne.rest.jpa.identityservice.model.UserModel;
import java.security.Principal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

class UserServiceImplTest {
  private final UserRepository repository = mock(UserRepository.class);
  private final UserSpecifications specifications = mock(UserSpecifications.class);
  private final UserServiceImpl service = new UserServiceImpl(repository, specifications);

  @Test
  void meIsTheUserWhoseUuidIsThePrincipalName() {
    var user = user();
    Principal principal = () -> user.getUuid().toString();
    when(repository.findByUuid(user.getUuid())).thenReturn(Optional.of(user));

    assertThat(service.me(principal)).isSameAs(user);
  }

  @Test
  void findsUserByEmail() {
    var user = user();
    when(repository.findByEmail("ada@example.com")).thenReturn(Optional.of(user));

    assertThat(service.findByEmail(null, "ada@example.com")).isSameAs(user);
  }

  @Test
  void rejectsEmailsThatDoNotExist() {
    when(repository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.findByEmail(null, "missing@example.com"))
        .isInstanceOf(NotFoundException.class)
        .hasMessage(ErrorMessage.USER_NOT_FOUND.getCode());
  }

  @Test
  void rejectsUuidsThatDoNotExist() {
    var uuid = UUID.randomUUID();
    when(repository.findByUuid(uuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.findByUuid(null, uuid))
        .isInstanceOf(NotFoundException.class)
        .hasMessage(ErrorMessage.USER_NOT_FOUND.getCode());
  }

  @Test
  void searchesWithTheSpecificationBuiltFromTheFilter() {
    var filter = FilterUser.builder().name("Ada").build();
    var pageable = PageRequest.of(0, 10);
    Specification<UserModel> specification = (root, query, cb) -> null;
    var page = new PageImpl<>(List.of(user()), pageable, 1);
    when(specifications.withFilter(filter)).thenReturn(specification);
    when(repository.findAll(specification, pageable)).thenReturn(page);

    assertThat(service.findAll(null, filter, pageable)).isSameAs(page);
  }

  @Test
  void createFlushesSoConstraintErrorsSurfaceWhileKeycloakCanStillBeCompensated() {
    var user = user();
    when(repository.saveAndFlush(user)).thenReturn(user);

    assertThat(service.create(null, user)).isSameAs(user);
    verify(repository).saveAndFlush(user);
  }

  @Test
  void deletesUserAndFlushesSoConstraintErrorsSurfaceBeforeKeycloak() {
    var user = user();

    assertThat(service.deleteByUuid(null, user)).isTrue();
    verify(repository).delete(user);
    verify(repository).flush();
  }

  private UserModel user() {
    return UserModel.builder()
        .uuid(UUID.randomUUID())
        .name("Ada")
        .surname("Lovelace")
        .email("ada@example.com")
        .phoneNumber("+390000000000")
        .build();
  }
}
