package it.asansonne.common.graphql.jpa.kc.csr.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.graphql.jpa.kc.csr.repository.UserRepository;
import it.asansonne.common.graphql.jpa.kc.csr.repository.specification.UserSpecifications;
import it.asansonne.common.graphql.jpa.kc.csr.service.UserService;
import it.asansonne.common.graphql.jpa.kc.enums.ErrorMessage;
import it.asansonne.common.graphql.jpa.kc.model.UserModel;
import it.asansonne.common.identity.dto.request.FilterUser;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

class UserServiceImplTest {
  private final UserRepository repository = mock(UserRepository.class);
  private final UserSpecifications specifications = mock(UserSpecifications.class);
  private final UserServiceImpl service = new UserServiceImpl(repository, specifications);

  @Test
  void serviceCanBeCreatedBySpringWithTheScannedSpecifications() {
    try (var context = new AnnotationConfigApplicationContext()) {
      context.registerBean(UserRepository.class, () -> mock(UserRepository.class));
      context.scan(UserSpecifications.class.getPackageName());
      context.registerBean(UserServiceImpl.class);
      context.refresh();

      assertThat(context.getBean(UserService.class)).isNotNull();
    }
  }

  @Test
  void findsUserByEmail() {
    var user = user();
    when(repository.findByEmail("ada@example.com")).thenReturn(Optional.of(user));

    assertThat(service.userByEmail(null, "ada@example.com")).isSameAs(user);
  }

  @Test
  void rejectsEmailsThatDoNotExist() {
    when(repository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.userByEmail(null, "missing@example.com"))
        .isInstanceOf(NotFoundException.class)
        .hasMessage(ErrorMessage.USER_NOT_FOUND.getCode());
  }

  @Test
  void findsUserByUuid() {
    var user = user();
    when(repository.findByUuid(user.getUuid())).thenReturn(Optional.of(user));

    assertThat(service.findByUuid(null, user.getUuid())).isSameAs(user);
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
  void findsUsersByActiveFlag() {
    var pageable = PageRequest.of(0, 10);
    var page = new PageImpl<>(List.of(user()), pageable, 1);
    when(repository.findByIsActive(true, pageable)).thenReturn(page);

    assertThat(service.findByIsActive(null, true, pageable)).isSameAs(page);
  }

  @Test
  void createsAndUpdatesThroughTheRepository() {
    var user = user();
    when(repository.saveAndFlush(user)).thenReturn(user);
    when(repository.existsByUuid(user.getUuid())).thenReturn(true);

    assertThat(service.create(null, user)).isSameAs(user);
    assertThat(service.update(null, user)).isSameAs(user);
  }

  @Test
  void updateOfMissingUserReportsUserNotFound() {
    var user = user();
    when(repository.existsByUuid(user.getUuid())).thenReturn(false);

    assertThatThrownBy(() -> service.update(null, user))
        .isInstanceOf(NotFoundException.class)
        .hasMessage(ErrorMessage.USER_NOT_FOUND.getCode());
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
