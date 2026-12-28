package it.asansonne.common.keycloak.component.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.asansonne.common.keycloak.dto.input.CreateKcUser;
import it.asansonne.common.keycloak.dto.input.UpdateKcGroup;
import it.asansonne.common.keycloak.dto.output.KcUser;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import it.asansonne.common.keycloak.dto.output.KcGroup;
import it.asansonne.common.keycloak.service.KcService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class KcComponentImplTest {
  private final KcService service = mock(KcService.class);
  private final KcComponentImpl component = new KcComponentImpl(service);

  @Test
  void updatesGroupThroughTheService() {
    var uuid = UUID.randomUUID();
    var request = UpdateKcGroup.builder().name("admin").build();
    var group = new KcGroup(uuid, "admin", "/admin", Map.of(), List.of());
    when(service.updateKcGroup(uuid, request)).thenReturn(group);

    assertThat(component.updateKcGroup(uuid, request)).isSameAs(group);
  }

  @Test
  void createdUserIsAddedToTheRequestedGroup() {
    var request = createKcUser();
    var user = kcUser();
    when(service.createKcUser(request)).thenReturn(user);

    assertThat(component.createKcUser(request)).isSameAs(user);
    verify(service).addUserToGroup(user.id(), request.groupUuid());
    verify(service, never()).deleteKcUser(user.id());
  }

  @Test
  void failureToJoinTheGroupRemovesTheUserAndRethrows() {
    var request = createKcUser();
    var user = kcUser();
    var groupError = new KeycloakCallException("error.keycloak.call");
    when(service.createKcUser(request)).thenReturn(user);
    doThrow(groupError).when(service).addUserToGroup(user.id(), request.groupUuid());

    assertThatThrownBy(() -> component.createKcUser(request)).isSameAs(groupError);
    verify(service).deleteKcUser(user.id());
  }

  @Test
  void failedRemovalKeepsTheGroupErrorAndAttachesTheRemovalOne() {
    var request = createKcUser();
    var user = kcUser();
    var groupError = new KeycloakCallException("error.keycloak.call");
    var removalError = new KeycloakCallException("error.keycloak.call");
    when(service.createKcUser(request)).thenReturn(user);
    doThrow(groupError).when(service).addUserToGroup(user.id(), request.groupUuid());
    when(service.deleteKcUser(user.id())).thenThrow(removalError);

    assertThatThrownBy(() -> component.createKcUser(request))
        .isSameAs(groupError)
        .satisfies(error -> assertThat(error.getSuppressed()).containsExactly(removalError));
  }

  @Test
  void readsAndOtherChangesGoThroughTheService() {
    var uuid = UUID.randomUUID();
    var user = kcUser();
    when(service.findUserByUuid(uuid)).thenReturn(user);
    when(service.findByEmail("ada@example.com")).thenReturn(user);
    when(service.deleteKcGroup(uuid)).thenReturn(true);
    when(service.disableKcUser(uuid, false)).thenReturn(true);

    assertThat(component.findByUuid(uuid)).isSameAs(user);
    assertThat(component.findByEmail("ada@example.com")).isSameAs(user);
    assertThat(component.deleteKcGroup(uuid)).isTrue();
    assertThat(component.disableKcUser(uuid, false)).isTrue();
  }

  private CreateKcUser createKcUser() {
    return CreateKcUser.builder()
        .name("Ada")
        .surname("Lovelace")
        .email("ada@example.com")
        .passwordTemp("Temp-Password-1")
        .groupUuid(UUID.randomUUID())
        .build();
  }

  private KcUser kcUser() {
    return KcUser.builder().id(UUID.randomUUID()).email("ada@example.com").build();
  }
}
