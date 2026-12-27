package it.asansonne.rest.jpa.identityservice.csr.component.impl;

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
import it.asansonne.common.identity.dto.request.CreateGroup;
import it.asansonne.common.identity.dto.request.UpdateGroup;
import it.asansonne.common.keycloak.component.KcComponent;
import it.asansonne.common.keycloak.dto.output.KcGroup;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import it.asansonne.rest.jpa.identityservice.csr.service.GroupService;
import it.asansonne.rest.jpa.identityservice.enums.ErrorMessage;
import it.asansonne.rest.jpa.identityservice.mapper.GroupMapper;
import it.asansonne.rest.jpa.identityservice.model.GroupModel;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

class GroupComponentImplTest {
  private final GroupService service = mock(GroupService.class);
  private final KcComponent kcComponent = mock(KcComponent.class);
  private final GroupComponentImpl component =
      new GroupComponentImpl(service, new GroupMapper(), kcComponent);

  @Nested
  class Update {

    @Test
    void updatesGroupDescriptionKeepingExistingGroup() {
      var uuid = UUID.randomUUID();
      when(service.findByUuid(null, uuid)).thenReturn(groupModel(uuid, "admin", "Vecchia"));
      when(service.update(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

      var group = component.updateByUuid(null, uuid, UpdateGroup.builder()
          .description("Nuova descrizione").build());

      assertThat(group.uuid()).isEqualTo(uuid);
      assertThat(group.role()).isEqualTo("admin");
      assertThat(group.description()).isEqualTo("Nuova descrizione");
    }

    @Test
    void updateWithoutDescriptionKeepsCurrentDescription() {
      var uuid = UUID.randomUUID();
      when(service.findByUuid(null, uuid)).thenReturn(groupModel(uuid, "admin", "Vecchia"));
      when(service.update(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

      var group = component.updateByUuid(null, uuid, UpdateGroup.builder().build());

      assertThat(group.description()).isEqualTo("Vecchia");
    }

  }

  @Nested
  class Delete {

    @Test
    void deletesEmptyGroupFromDatabaseBeforeKeycloak() {
      var uuid = UUID.randomUUID();
      var model = groupModel(uuid, "admin", "Amministratori");
      when(service.findByUuid(null, uuid)).thenReturn(model);
      when(service.hasUsers(model)).thenReturn(false);
      when(service.deleteByUuid(null, model)).thenReturn(true);
      when(kcComponent.deleteKcGroup(uuid)).thenReturn(true);

      assertThat(component.deleteByUuid(null, uuid)).isTrue();

      var order = inOrder(service, kcComponent);
      order.verify(service).findByUuid(null, uuid);
      order.verify(service).deleteByUuid(null, model);
      order.verify(kcComponent).deleteKcGroup(uuid);
    }

    @Test
    void missingGroupFailsWithNotFoundWithoutTouchingKeycloak() {
      var uuid = UUID.randomUUID();
      when(service.findByUuid(null, uuid))
          .thenThrow(new NotFoundException(ErrorMessage.GROUP_NOT_FOUND.getCode()));

      assertThatThrownBy(() -> component.deleteByUuid(null, uuid))
          .isInstanceOf(NotFoundException.class);
      verify(kcComponent, never()).deleteKcGroup(any());
    }

    @Test
    void groupWithUsersIsNotDeleted() {
      var uuid = UUID.randomUUID();
      var model = groupModel(uuid, "admin", "Amministratori");
      when(service.findByUuid(null, uuid)).thenReturn(model);
      when(service.hasUsers(model)).thenReturn(true);

      assertThatThrownBy(() -> component.deleteByUuid(null, uuid))
          .isInstanceOf(ConflictException.class)
          .hasMessage(ErrorMessage.GROUP_NOT_EMPTY.getCode());
      verify(service, never()).deleteByUuid(any(), any());
      verify(kcComponent, never()).deleteKcGroup(any());
    }

    @Test
    void keycloakFailurePropagatesSoTheDatabaseDeletionRollsBack() {
      var uuid = UUID.randomUUID();
      var model = groupModel(uuid, "admin", "Amministratori");
      var keycloakError = new KeycloakCallException("error.keycloak.call");
      when(service.findByUuid(null, uuid)).thenReturn(model);
      when(service.deleteByUuid(null, model)).thenReturn(true);
      when(kcComponent.deleteKcGroup(uuid)).thenThrow(keycloakError);

      assertThatThrownBy(() -> component.deleteByUuid(null, uuid)).isSameAs(keycloakError);
    }

    @Test
    void keycloakRefusingTheDeletionFailsSoTheDatabaseDeletionRollsBack() {
      var uuid = UUID.randomUUID();
      var model = groupModel(uuid, "admin", "Amministratori");
      when(service.findByUuid(null, uuid)).thenReturn(model);
      when(service.deleteByUuid(null, model)).thenReturn(true);
      when(kcComponent.deleteKcGroup(uuid)).thenReturn(false);

      assertThatThrownBy(() -> component.deleteByUuid(null, uuid))
          .isInstanceOf(KeycloakCallException.class)
          .hasMessage(ErrorMessage.KEYCLOAK_DELETE_GROUP_ERROR.getCode());
    }

    @Test
    void deleteRunsInADatabaseTransaction() throws NoSuchMethodException {
      var method = GroupComponentImpl.class
          .getMethod("deleteByUuid", java.security.Principal.class, UUID.class);

      assertThat(method.getAnnotation(Transactional.class)).isNotNull();
    }
  }

  @Nested
  class Create {

    @Test
    void createsGroupOnKeycloakAndSavesItsDataInTheDatabase() {
      var kcGroup = kcGroup(UUID.randomUUID(), "editor", "Redattori");
      when(kcComponent.createKcGroup(any())).thenReturn(kcGroup);
      when(service.create(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

      var group = component.create(null, CreateGroup.builder()
          .role("editor").description("Redattori").build());

      var captor = ArgumentCaptor.forClass(GroupModel.class);
      verify(service).create(eq(null), captor.capture());
      assertThat(captor.getValue().getUuid()).isEqualTo(kcGroup.id());
      assertThat(captor.getValue().getRole()).isEqualTo("editor");
      assertThat(captor.getValue().getPath()).isEqualTo("/editor");
      assertThat(captor.getValue().getDescription()).isEqualTo("Redattori");
      assertThat(group.uuid()).isEqualTo(kcGroup.id());
    }

    @Test
    void duplicateRoleRemovesTheKeycloakGroupAndKeepsTheSpecificError() {
      var kcGroup = kcGroup(UUID.randomUUID(), "editor", "Redattori");
      when(kcComponent.createKcGroup(any())).thenReturn(kcGroup);
      when(service.create(any(), any())).thenThrow(new DataIntegrityViolationException(
          "duplicate", new SQLException("duplicate key value violates unique constraint on role")));

      assertThatThrownBy(() -> component.create(null, CreateGroup.builder().role("editor").build()))
          .isInstanceOf(DataIntegrityException.class)
          .hasMessage(ErrorMessage.GROUP_ROLE_DUPLICATE.getCode());
      verify(kcComponent).deleteKcGroup(kcGroup.id());
    }

    @Test
    void anyDatabaseErrorRemovesTheKeycloakGroupAndRethrows() {
      var kcGroup = kcGroup(UUID.randomUUID(), "editor", "Redattori");
      var databaseDown = new IllegalStateException("database down");
      when(kcComponent.createKcGroup(any())).thenReturn(kcGroup);
      when(service.create(any(), any())).thenThrow(databaseDown);

      assertThatThrownBy(() -> component.create(null, CreateGroup.builder().role("editor").build()))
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

      assertThatThrownBy(() -> component.create(null, CreateGroup.builder().role("editor").build()))
          .isSameAs(databaseDown)
          .satisfies(error -> assertThat(error.getSuppressed()).containsExactly(keycloakDown));
    }
  }

  private GroupModel groupModel(UUID uuid, String role, String description) {
    return GroupModel.builder()
        .uuid(uuid)
        .role(role)
        .path("/" + role)
        .description(description)
        .build();
  }

  private KcGroup kcGroup(UUID id, String name, String description) {
    return new KcGroup(id, name, "/" + name,
        Map.of(KcGroup.DESCRIPTION, List.of(description)), List.of());
  }
}
