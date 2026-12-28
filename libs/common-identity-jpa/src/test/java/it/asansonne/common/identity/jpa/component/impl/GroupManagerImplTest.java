package it.asansonne.common.identity.jpa.component.impl;

import static it.asansonne.common.identity.jpa.enums.ErrorMessage.GROUP_NOT_FOUND;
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

import it.asansonne.common.core.exception.custom.ConflictException;
import it.asansonne.common.core.exception.custom.DataIntegrityException;
import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.identity.jpa.enums.ErrorMessage;
import it.asansonne.common.identity.dto.request.CreateGroup;
import it.asansonne.common.identity.dto.request.UpdateGroup;
import it.asansonne.common.identity.jpa.model.GroupModel;
import it.asansonne.common.identity.jpa.service.GroupService;
import it.asansonne.common.keycloak.component.KcComponent;
import it.asansonne.common.keycloak.dto.input.CreateKcGroup;
import it.asansonne.common.keycloak.dto.input.UpdateKcGroup;
import it.asansonne.common.keycloak.dto.output.KcGroup;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import java.security.Principal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

class GroupManagerImplTest {
  private final GroupService service = mock(GroupService.class);
  private final KcComponent kcComponent = mock(KcComponent.class);
  private final GroupManagerImpl manager =
      new GroupManagerImpl(service, kcComponent);

  @Nested
  class Create {

    @Test
    void createsGroupOnKeycloakAndSavesItsDataInTheDatabase() {
      // Sostituisce createsGroupFromInputWithEmptyPath: uuid e path ora arrivano da Keycloak.
      var kcGroup = kcGroup(UUID.randomUUID(), "editor", "Redattori");
      when(kcComponent.createKcGroup(any())).thenReturn(kcGroup);
      when(service.create(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

      var group = manager.create(null, CreateGroup.builder()
          .role("editor").description("Redattori").build());

      var kcCaptor = ArgumentCaptor.forClass(CreateKcGroup.class);
      verify(kcComponent).createKcGroup(kcCaptor.capture());
      assertThat(kcCaptor.getValue().name()).isEqualTo("editor");
      var captor = ArgumentCaptor.forClass(GroupModel.class);
      verify(service).create(eq(null), captor.capture());
      assertThat(captor.getValue().getUuid()).isEqualTo(kcGroup.id());
      assertThat(captor.getValue().getRole()).isEqualTo("editor");
      assertThat(captor.getValue().getPath()).isEqualTo("/editor");
      assertThat(captor.getValue().getDescription()).isEqualTo("Redattori");
      assertThat(group.getUuid()).isEqualTo(kcGroup.id());
    }

    @Test
    void createsGroupWhenSavedEntityHasNoUsersList() {
      when(kcComponent.createKcGroup(any()))
          .thenReturn(kcGroup(UUID.randomUUID(), "editor", "Redattori"));
      var input = CreateGroup.builder().role("editor").description("Redattori").build();
      when(service.create(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

      assertThat(manager.create(null, input).getRole()).isEqualTo("editor");
    }

    @Test
    void duplicateRoleRemovesTheKeycloakGroupAndKeepsTheSpecificError() {
      var kcGroup = kcGroup(UUID.randomUUID(), "editor", "Redattori");
      when(kcComponent.createKcGroup(any())).thenReturn(kcGroup);
      when(service.create(any(), any())).thenThrow(new DataIntegrityViolationException(
          "duplicate", new SQLException("duplicate key value violates unique constraint on role")));

      assertThatThrownBy(() -> manager.create(null, CreateGroup.builder().role("editor").build()))
          .isInstanceOf(DataIntegrityException.class)
          .hasMessage(ErrorMessage.GROUP_ROLE_DUPLICATE.getCode());
      verify(kcComponent).deleteKcGroup(kcGroup.id());
    }

    @Test
    void otherIntegrityErrorsUseTheGenericGroupCode() {
      when(kcComponent.createKcGroup(any()))
          .thenReturn(kcGroup(UUID.randomUUID(), "editor", "Redattori"));
      when(service.create(any(), any())).thenThrow(new DataIntegrityViolationException(
          "check", new SQLException("violates check constraint on path")));

      assertThatThrownBy(() -> manager.create(null, CreateGroup.builder().role("editor").build()))
          .isInstanceOf(DataIntegrityException.class)
          .hasMessage("error.identity.group.data.integrity");
    }

    @Test
    void anyDatabaseErrorRemovesTheKeycloakGroupAndRethrows() {
      var kcGroup = kcGroup(UUID.randomUUID(), "editor", "Redattori");
      var databaseDown = new IllegalStateException("database down");
      when(kcComponent.createKcGroup(any())).thenReturn(kcGroup);
      when(service.create(any(), any())).thenThrow(databaseDown);

      assertThatThrownBy(() -> manager.create(null, CreateGroup.builder().role("editor").build()))
          .isSameAs(databaseDown);
      verify(kcComponent).deleteKcGroup(kcGroup.id());
    }

    @Test
    void failedCompensationKeepsTheOriginalError() {
      var kcGroup = kcGroup(UUID.randomUUID(), "editor", "Redattori");
      var databaseDown = new IllegalStateException("database down");
      var keycloakDown = new KeycloakCallException("error.keycloak.call");
      when(kcComponent.createKcGroup(any())).thenReturn(kcGroup);
      when(service.create(any(), any())).thenThrow(databaseDown);
      doThrow(keycloakDown).when(kcComponent).deleteKcGroup(kcGroup.id());

      assertThatThrownBy(() -> manager.create(null, CreateGroup.builder().role("editor").build()))
          .isSameAs(databaseDown)
          .satisfies(error -> assertThat(error.getSuppressed()).containsExactly(keycloakDown));
    }
  }

  @Nested
  class Delete {

    @Test
    void deletesGroupThroughService() {
      var uuid = UUID.randomUUID();
      var model = groupModel("admin", "Amministratori");
      when(service.findByUuid(null, uuid)).thenReturn(model);
      when(service.hasUsers(model)).thenReturn(false);
      when(service.deleteByUuid(null, model)).thenReturn(true);
      when(kcComponent.deleteKcGroup(uuid)).thenReturn(true);

      assertThat(manager.deleteByUuid(null, uuid)).isTrue();
      verify(service).deleteByUuid(null, model);
    }

    @Test
    void deletesFromDatabaseBeforeKeycloak() {
      var uuid = UUID.randomUUID();
      var model = groupModel("admin", "Amministratori");
      when(service.findByUuid(null, uuid)).thenReturn(model);
      when(service.deleteByUuid(null, model)).thenReturn(true);
      when(kcComponent.deleteKcGroup(uuid)).thenReturn(true);

      manager.deleteByUuid(null, uuid);

      var order = inOrder(service, kcComponent);
      order.verify(service).findByUuid(null, uuid);
      order.verify(service).deleteByUuid(null, model);
      order.verify(kcComponent).deleteKcGroup(uuid);
    }

    @Test
    void missingGroupFailsWithNotFoundWithoutTouchingKeycloak() {
      var uuid = UUID.randomUUID();
      when(service.findByUuid(null, uuid))
          .thenThrow(new NotFoundException(GROUP_NOT_FOUND.getCode()));

      assertThatThrownBy(() -> manager.deleteByUuid(null, uuid))
          .isInstanceOf(NotFoundException.class);
      verify(kcComponent, never()).deleteKcGroup(any());
    }

    @Test
    void groupWithUsersIsNotDeleted() {
      var uuid = UUID.randomUUID();
      var model = groupModel("admin", "Amministratori");
      when(service.findByUuid(null, uuid)).thenReturn(model);
      when(service.hasUsers(model)).thenReturn(true);

      assertThatThrownBy(() -> manager.deleteByUuid(null, uuid))
          .isInstanceOf(ConflictException.class)
          .hasMessage(ErrorMessage.GROUP_NOT_EMPTY.getCode());
      verify(service, never()).deleteByUuid(any(), any());
      verify(kcComponent, never()).deleteKcGroup(any());
    }

    @Test
    void keycloakFailurePropagatesSoTheDatabaseDeletionRollsBack() {
      var uuid = UUID.randomUUID();
      var model = groupModel("admin", "Amministratori");
      var keycloakError = new KeycloakCallException("error.keycloak.call");
      when(service.findByUuid(null, uuid)).thenReturn(model);
      when(service.deleteByUuid(null, model)).thenReturn(true);
      when(kcComponent.deleteKcGroup(uuid)).thenThrow(keycloakError);

      assertThatThrownBy(() -> manager.deleteByUuid(null, uuid)).isSameAs(keycloakError);
    }

    @Test
    void keycloakRefusingTheDeletionFailsSoTheDatabaseDeletionRollsBack() {
      var uuid = UUID.randomUUID();
      var model = groupModel("admin", "Amministratori");
      when(service.findByUuid(null, uuid)).thenReturn(model);
      when(service.deleteByUuid(null, model)).thenReturn(true);
      when(kcComponent.deleteKcGroup(uuid)).thenReturn(false);

      assertThatThrownBy(() -> manager.deleteByUuid(null, uuid))
          .isInstanceOf(KeycloakCallException.class)
          .hasMessage(ErrorMessage.KEYCLOAK_DELETE_GROUP_ERROR.getCode());
    }

    @Test
    void deleteRunsInADatabaseTransaction() throws NoSuchMethodException {
      var method = GroupManagerImpl.class
          .getMethod("deleteByUuid", Principal.class, UUID.class);

      assertThat(method.getAnnotation(Transactional.class)).isNotNull();
    }
  }

  @Nested
  class Update {

    @Test
    void updatesGroupDescriptionByUuid() {
      var uuid = UUID.randomUUID();
      var input = UpdateGroup.builder().description("Nuova descrizione").build();
      when(service.findByUuid(null, uuid)).thenReturn(groupModel("admin", "Vecchia"));
      when(service.update(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

      var group = manager.updateByUuid(null, uuid, input);

      assertThat(group.getRole()).isEqualTo("admin");
      assertThat(group.getDescription()).isEqualTo("Nuova descrizione");
    }

    @Test
    void updateWithoutDescriptionKeepsCurrentDescription() {
      var uuid = UUID.randomUUID();
      when(service.findByUuid(null, uuid)).thenReturn(groupModel("admin", "Vecchia"));
      when(service.update(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

      var group = manager.updateByUuid(null, uuid, UpdateGroup.builder().build());

      assertThat(group.getDescription()).isEqualTo("Vecchia");
    }

    @Test
    void updateOfMissingGroupFailsWithNotFound() {
      var uuid = UUID.randomUUID();
      when(service.findByUuid(null, uuid))
          .thenThrow(new NotFoundException(GROUP_NOT_FOUND.getCode()));

      assertThatThrownBy(() -> manager.updateByUuid(null, uuid, UpdateGroup.builder().build()))
          .isInstanceOf(NotFoundException.class);
      verify(service, never()).update(any(), any());
    }

    @Test
    void newDescriptionIsSentToKeycloakAfterTheDatabase() {
      // Sostituisce updateOnlyTouchesTheDatabase: con E1.4 la descrizione va anche su Keycloak.
      var uuid = UUID.randomUUID();
      when(service.findByUuid(null, uuid)).thenReturn(groupModel("admin", "Vecchia"));
      when(service.update(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

      manager.updateByUuid(null, uuid, UpdateGroup.builder().description("Nuova").build());

      var order = inOrder(service, kcComponent);
      order.verify(service).update(eq(null), any());
      order.verify(kcComponent).updateKcGroup(uuid, UpdateKcGroup.builder()
          .attributes(Map.of(KcGroup.DESCRIPTION, List.of("Nuova"))).build());
    }

    @Test
    void updateWithoutDescriptionDoesNotCallKeycloak() {
      var uuid = UUID.randomUUID();
      when(service.findByUuid(null, uuid)).thenReturn(groupModel("admin", "Vecchia"));
      when(service.update(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

      manager.updateByUuid(null, uuid, UpdateGroup.builder().build());

      verify(kcComponent, never()).updateKcGroup(any(), any());
    }

    @Test
    void keycloakFailureOnUpdatePropagatesSoTheDatabaseUpdateRollsBack() {
      var uuid = UUID.randomUUID();
      var keycloakError = new KeycloakCallException("error.keycloak.call");
      when(service.findByUuid(null, uuid)).thenReturn(groupModel("admin", "Vecchia"));
      when(service.update(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));
      when(kcComponent.updateKcGroup(eq(uuid), any())).thenThrow(keycloakError);

      assertThatThrownBy(() -> manager.updateByUuid(null, uuid,
          UpdateGroup.builder().description("Nuova").build())).isSameAs(keycloakError);
    }

    @Test
    void updateRunsInADatabaseTransaction() throws NoSuchMethodException {
      var method = GroupManagerImpl.class
          .getMethod("updateByUuid", Principal.class, UUID.class, UpdateGroup.class);

      assertThat(method.getAnnotation(Transactional.class)).isNotNull();
    }
  }

  private GroupModel groupModel(String role, String description) {
    return GroupModel.builder()
        .role(role)
        .path("/" + role)
        .description(description)
        .users(List.of())
        .build();
  }

  private KcGroup kcGroup(UUID id, String name, String description) {
    return new KcGroup(id, name, "/" + name,
        Map.of(KcGroup.DESCRIPTION, List.of(description)), List.of());
  }
}
