package it.asansonne.rest.jpa.identityservice.csr.component.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.asansonne.common.identity.dto.request.UpdateGroup;
import it.asansonne.common.keycloak.component.KcComponent;
import it.asansonne.rest.jpa.identityservice.csr.service.GroupService;
import it.asansonne.rest.jpa.identityservice.mapper.GroupMapper;
import it.asansonne.rest.jpa.identityservice.model.GroupModel;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GroupComponentImplTest {
  private final GroupService service = mock(GroupService.class);
  private final KcComponent kcComponent = mock(KcComponent.class);
  private final GroupComponentImpl component =
      new GroupComponentImpl(service, new GroupMapper(), kcComponent);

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

  @Test
  void deletesGroupFromServiceWhenKeycloakDeletionSucceeds() {
    var uuid = UUID.randomUUID();
    var model = groupModel(uuid, "admin", "Amministratori");
    when(kcComponent.deleteKcGroup(uuid)).thenReturn(true);
    when(service.findByUuid(null, uuid)).thenReturn(model);
    when(service.deleteByUuid(null, model)).thenReturn(true);

    assertThat(component.deleteByUuid(null, uuid)).isTrue();
    verify(service).deleteByUuid(null, model);
  }

  @Test
  void doesNotDeleteFromServiceWhenKeycloakDeletionFails() {
    var uuid = UUID.randomUUID();
    when(kcComponent.deleteKcGroup(uuid)).thenReturn(false);

    assertThat(component.deleteByUuid(null, uuid)).isFalse();
    verify(service, never()).deleteByUuid(any(), any());
  }

  private GroupModel groupModel(UUID uuid, String role, String description) {
    return GroupModel.builder()
        .uuid(uuid)
        .role(role)
        .path("/" + role)
        .description(description)
        .build();
  }
}
