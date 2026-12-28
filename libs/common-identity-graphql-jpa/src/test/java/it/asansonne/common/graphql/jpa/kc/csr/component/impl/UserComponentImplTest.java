package it.asansonne.common.graphql.jpa.kc.csr.component.impl;

import static it.asansonne.common.identity.jpa.enums.ErrorMessage.GROUP_NOT_FOUND;
import static it.asansonne.common.identity.jpa.enums.ErrorMessage.USER_NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.asansonne.common.core.exception.custom.DataIntegrityException;
import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.graphql.jpa.kc.enums.ErrorMessage;
import it.asansonne.common.graphql.jpa.kc.mapper.UserMapper;
import it.asansonne.common.identity.dto.request.CreateUser;
import it.asansonne.common.identity.dto.request.FilterUser;
import it.asansonne.common.identity.dto.request.UpdateUser;
import it.asansonne.common.identity.jpa.model.GroupModel;
import it.asansonne.common.identity.jpa.model.UserModel;
import it.asansonne.common.identity.jpa.service.GroupService;
import it.asansonne.common.identity.jpa.service.UserService;
import it.asansonne.common.keycloak.component.KcComponent;
import it.asansonne.common.keycloak.dto.input.UpdateKcUser;
import it.asansonne.common.keycloak.dto.output.KcUser;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import java.security.Principal;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

class UserComponentImplTest {
  private final UserService service = mock(UserService.class);
  private final KcComponent kcComponent = mock(KcComponent.class);
  private final GroupService groupService = mock(GroupService.class);
  private final UserComponentImpl component =
      new UserComponentImpl(service, new UserMapper(), kcComponent, groupService);

  @Nested
  class Read {

    @Test
    void findsUserByEmail() {
      when(service.findByEmail(null, "ada@example.com")).thenReturn(user("ada@example.com"));

      assertThat(component.userByEmail(null, "ada@example.com").email())
          .isEqualTo("ada@example.com");
    }

    @Test
    void findsUserByUuid() {
      var user = user("ada@example.com");
      when(service.findByUuid(null, user.getUuid())).thenReturn(user);

      var dto = component.findByUuid(null, user.getUuid());

      assertThat(dto.uuid()).isEqualTo(user.getUuid());
      assertThat(dto.email()).isEqualTo("ada@example.com");
    }

    @Test
    void findsUsersByActiveFlag() {
      var pageable = PageRequest.of(0, 10);
      var page = new PageImpl<>(List.of(user("ada@example.com")), pageable, 1);
      when(service.findByIsActive(null, true, pageable)).thenReturn(page);

      var result = component.findByIsActive(null, true, pageable);

      assertThat(result.content()).extracting("email").containsExactly("ada@example.com");
      assertThat(result.totalElements()).isEqualTo(1);
    }

    @Test
    void searchesUsersWithTheGivenFilter() {
      var pageable = PageRequest.of(0, 10);
      var filter = FilterUser.builder().name("Ada").build();
      var page = new PageImpl<>(List.of(user("ada@example.com")), pageable, 1);
      when(service.findAll(null, filter, pageable)).thenReturn(page);

      var result = component.findAll(null, filter, pageable);

      assertThat(result.content()).extracting("email").containsExactly("ada@example.com");
    }
  }

  @Nested
  class Create {

    @Test
    void createsUserOnKeycloakInTheGroupAndSavesItInTheDatabase() {
      var group = group();
      var kcUser = kcUser("ada@example.com");
      when(groupService.findByRole(null, "editor")).thenReturn(group);
      when(kcComponent.createKcUser(any())).thenReturn(kcUser);
      when(service.create(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

      var dto = component.create(null, createUser());

      var captor = ArgumentCaptor.forClass(UserModel.class);
      verify(service).create(eq(null), captor.capture());
      assertThat(captor.getValue().getUuid()).isEqualTo(kcUser.id());
      assertThat(captor.getValue().getEmail()).isEqualTo("ada@example.com");
      assertThat(captor.getValue().getPhoneNumber()).isEqualTo("+390000000000");
      assertThat(captor.getValue().getGroup()).isSameAs(group);
      assertThat(dto.uuid()).isEqualTo(kcUser.id());
    }

    @Test
    void duplicateEmailRemovesTheKeycloakUserAndKeepsTheSpecificError() {
      var kcUser = kcUser("ada@example.com");
      when(groupService.findByRole(null, "editor")).thenReturn(group());
      when(kcComponent.createKcUser(any())).thenReturn(kcUser);
      when(service.create(any(), any())).thenThrow(new DataIntegrityViolationException(
          "duplicate",
          new SQLException("duplicate key value violates unique constraint on email")));

      assertThatThrownBy(() -> component.create(null, createUser()))
          .isInstanceOf(DataIntegrityException.class)
          .hasMessage(ErrorMessage.EMAIL_DUPLICATE.getCode());
      verify(kcComponent).deleteKcUser(kcUser.id());
    }

    @Test
    void missingPhoneNumberKeepsTheSpecificError() {
      when(groupService.findByRole(null, "editor")).thenReturn(group());
      when(kcComponent.createKcUser(any())).thenReturn(kcUser("ada@example.com"));
      when(service.create(any(), any())).thenThrow(new DataIntegrityViolationException(
          "null", new SQLException("null value in column phone_number violates not-null")));

      assertThatThrownBy(() -> component.create(null, createUser()))
          .isInstanceOf(DataIntegrityException.class)
          .hasMessage(ErrorMessage.USER_PHONE_REQUIRED.getCode());
    }

    @Test
    void anyDatabaseErrorRemovesTheKeycloakUserAndRethrows() {
      var kcUser = kcUser("ada@example.com");
      var databaseDown = new IllegalStateException("database down");
      when(groupService.findByRole(null, "editor")).thenReturn(group());
      when(kcComponent.createKcUser(any())).thenReturn(kcUser);
      when(service.create(any(), any())).thenThrow(databaseDown);

      assertThatThrownBy(() -> component.create(null, createUser())).isSameAs(databaseDown);
      verify(kcComponent).deleteKcUser(kcUser.id());
    }

    @Test
    void failedCompensationKeepsTheOriginalError() {
      var kcUser = kcUser("ada@example.com");
      var databaseDown = new IllegalStateException("database down");
      var keycloakDown = new KeycloakCallException("error.keycloak.call");
      when(groupService.findByRole(null, "editor")).thenReturn(group());
      when(kcComponent.createKcUser(any())).thenReturn(kcUser);
      when(service.create(any(), any())).thenThrow(databaseDown);
      doThrow(keycloakDown).when(kcComponent).deleteKcUser(kcUser.id());

      assertThatThrownBy(() -> component.create(null, createUser()))
          .isSameAs(databaseDown)
          .satisfies(error -> assertThat(error.getSuppressed()).containsExactly(keycloakDown));
    }

    @Test
    void unknownRoleFailsBeforeTouchingKeycloak() {
      when(groupService.findByRole(null, "editor"))
          .thenThrow(new NotFoundException(GROUP_NOT_FOUND.getCode()));

      assertThatThrownBy(() -> component.create(null, createUser()))
          .isInstanceOf(NotFoundException.class);
      verify(kcComponent, never()).createKcUser(any());
    }
  }

  @Nested
  class Update {

    @Test
    void updatesTheExistingUserKeepingItsIdentity() {
      var user = user("ada@example.com");
      when(service.findByUuid(null, user.getUuid())).thenReturn(user);
      when(service.update(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

      var dto = component.updateByUuid(null, user.getUuid(), UpdateUser.builder()
          .phoneNumber("+391111111111").build());

      assertThat(dto.uuid()).isEqualTo(user.getUuid());
      assertThat(dto.name()).isEqualTo("Ada");
      assertThat(dto.email()).isEqualTo("ada@example.com");
      assertThat(dto.phoneNumber()).isEqualTo("+391111111111");
    }

    @Test
    void phoneOnlyChangeDoesNotCallKeycloak() {
      var user = user("ada@example.com");
      when(service.findByUuid(null, user.getUuid())).thenReturn(user);
      when(service.update(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

      component.updateByUuid(null, user.getUuid(), UpdateUser.builder()
          .phoneNumber("+391111111111").build());

      verify(kcComponent, never()).updateKcUser(any(), any());
    }

    @Test
    void newEmailIsSentToKeycloakAfterTheDatabase() {
      var user = user("ada@example.com");
      when(service.findByUuid(null, user.getUuid())).thenReturn(user);
      when(service.update(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

      var dto = component.updateByUuid(null, user.getUuid(), UpdateUser.builder()
          .email("ada.lovelace@example.com").build());

      assertThat(dto.email()).isEqualTo("ada.lovelace@example.com");
      var order = inOrder(service, kcComponent);
      order.verify(service).update(eq(null), any());
      order.verify(kcComponent).updateKcUser(user.getUuid(),
          UpdateKcUser.builder().email("ada.lovelace@example.com").build());
    }

    @Test
    void sameEmailDoesNotCallKeycloak() {
      var user = user("ada@example.com");
      when(service.findByUuid(null, user.getUuid())).thenReturn(user);
      when(service.update(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

      component.updateByUuid(null, user.getUuid(), UpdateUser.builder()
          .email("ada@example.com").build());

      verify(kcComponent, never()).updateKcUser(any(), any());
    }

    @Test
    void duplicateEmailOnUpdateKeepsTheSpecificError() {
      var user = user("ada@example.com");
      when(service.findByUuid(null, user.getUuid())).thenReturn(user);
      when(service.update(any(), any())).thenThrow(new DataIntegrityViolationException(
          "duplicate",
          new SQLException("duplicate key value violates unique constraint on email")));

      assertThatThrownBy(() -> component.updateByUuid(null, user.getUuid(),
          UpdateUser.builder().email("taken@example.com").build()))
          .isInstanceOf(DataIntegrityException.class)
          .hasMessage(ErrorMessage.EMAIL_DUPLICATE.getCode());
      verify(kcComponent, never()).updateKcUser(any(), any());
    }

    @Test
    void keycloakFailureOnUpdatePropagatesSoTheDatabaseUpdateRollsBack() {
      var user = user("ada@example.com");
      var keycloakError = new KeycloakCallException("error.keycloak.call");
      when(service.findByUuid(null, user.getUuid())).thenReturn(user);
      when(service.update(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));
      when(kcComponent.updateKcUser(eq(user.getUuid()), any())).thenThrow(keycloakError);

      assertThatThrownBy(() -> component.updateByUuid(null, user.getUuid(),
          UpdateUser.builder().email("ada.lovelace@example.com").build()))
          .isSameAs(keycloakError);
    }

    @Test
    void updateOfMissingUserFailsWithNotFound() {
      var uuid = UUID.randomUUID();
      when(service.findByUuid(null, uuid))
          .thenThrow(new NotFoundException(USER_NOT_FOUND.getCode()));

      assertThatThrownBy(() -> component.updateByUuid(null, uuid, UpdateUser.builder().build()))
          .isInstanceOf(NotFoundException.class);
      verify(service, never()).update(any(), any());
    }

    @Test
    void updateRunsInADatabaseTransaction() throws NoSuchMethodException {
      var method = UserComponentImpl.class
          .getMethod("updateByUuid", Principal.class, UUID.class, UpdateUser.class);

      assertThat(method.getAnnotation(Transactional.class)).isNotNull();
    }
  }

  @Nested
  class Delete {

    @Test
    void deletesFromDatabaseBeforeKeycloak() {
      var user = user("ada@example.com");
      when(service.findByUuid(null, user.getUuid())).thenReturn(user);
      when(service.deleteByUuid(null, user)).thenReturn(true);
      when(kcComponent.deleteKcUser(user.getUuid())).thenReturn(true);

      assertThat(component.deleteByUuid(null, user.getUuid())).isTrue();

      var order = inOrder(service, kcComponent);
      order.verify(service).findByUuid(null, user.getUuid());
      order.verify(service).deleteByUuid(null, user);
      order.verify(kcComponent).deleteKcUser(user.getUuid());
    }

    @Test
    void missingUserFailsWithNotFoundWithoutTouchingKeycloak() {
      var uuid = UUID.randomUUID();
      when(service.findByUuid(null, uuid))
          .thenThrow(new NotFoundException(USER_NOT_FOUND.getCode()));

      assertThatThrownBy(() -> component.deleteByUuid(null, uuid))
          .isInstanceOf(NotFoundException.class);
      verify(kcComponent, never()).deleteKcUser(any());
    }

    @Test
    void keycloakFailurePropagatesSoTheDatabaseDeletionRollsBack() {
      var user = user("ada@example.com");
      var keycloakError = new KeycloakCallException("error.keycloak.call");
      when(service.findByUuid(null, user.getUuid())).thenReturn(user);
      when(service.deleteByUuid(null, user)).thenReturn(true);
      when(kcComponent.deleteKcUser(user.getUuid())).thenThrow(keycloakError);

      assertThatThrownBy(() -> component.deleteByUuid(null, user.getUuid()))
          .isSameAs(keycloakError);
    }

    @Test
    void keycloakRefusingTheDeletionFailsSoTheDatabaseDeletionRollsBack() {
      var user = user("ada@example.com");
      when(service.findByUuid(null, user.getUuid())).thenReturn(user);
      when(service.deleteByUuid(null, user)).thenReturn(true);
      when(kcComponent.deleteKcUser(user.getUuid())).thenReturn(false);

      assertThatThrownBy(() -> component.deleteByUuid(null, user.getUuid()))
          .isInstanceOf(KeycloakCallException.class)
          .hasMessage(ErrorMessage.KEYCLOAK_DELETE_USER_ERROR.getCode());
    }

    @Test
    void deleteRunsInADatabaseTransaction() throws NoSuchMethodException {
      var method = UserComponentImpl.class
          .getMethod("deleteByUuid", Principal.class, UUID.class);

      assertThat(method.getAnnotation(Transactional.class)).isNotNull();
    }
  }

  private UserModel user(String email) {
    return UserModel.builder()
        .uuid(UUID.randomUUID())
        .name("Ada")
        .surname("Lovelace")
        .email(email)
        .phoneNumber("+390000000000")
        .group(group())
        .build();
  }

  private GroupModel group() {
    return GroupModel.builder().role("editor").path("/editor").build();
  }

  private KcUser kcUser(String email) {
    return KcUser.builder()
        .id(UUID.randomUUID())
        .firstName("Ada")
        .lastName("Lovelace")
        .email(email)
        .build();
  }

  private CreateUser createUser() {
    return CreateUser.builder()
        .name("Ada")
        .surname("Lovelace")
        .email("ada@example.com")
        .pswTemp("Temp-Password-1")
        .phoneNumber("+390000000000")
        .role("editor")
        .build();
  }
}
