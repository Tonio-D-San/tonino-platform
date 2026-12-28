package it.asansonne.common.keycloak.service.impl;

import static it.asansonne.common.keycloak.service.impl.KcServiceImpl.KEYCLOAK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.asansonne.common.keycloak.config.KeycloakClientProperties;
import it.asansonne.common.keycloak.dto.input.CreateKcGroup;
import it.asansonne.common.keycloak.dto.input.UpdateKcGroup;
import it.asansonne.common.keycloak.dto.output.KcGroup;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import it.asansonne.common.keycloak.utils.AdminRestHeadersProvider;
import it.asansonne.common.rest.exception.handler.RestErrorHandler;
import it.asansonne.common.rest.executor.RestClientExecutor;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class KcServiceImplGroupTest {
  private static final String GROUPS_URL = "http://keycloak/admin/realms/tonino/groups";

  private final KeycloakClientProperties properties = mock(KeycloakClientProperties.class);
  private final AdminRestHeadersProvider headersProvider = mock(AdminRestHeadersProvider.class);
  private final RestErrorHandler errorHandler = mock(RestErrorHandler.class);
  private final RestClientExecutor restClient = mock(RestClientExecutor.class);
  private final KcServiceImpl service =
      new KcServiceImpl(properties, headersProvider, errorHandler, restClient);

  @BeforeEach
  void setUp() {
    when(properties.groupsUrl()).thenReturn(GROUPS_URL);
    when(headersProvider.build()).thenReturn(new HttpHeaders());
  }

  @Test
  void deletesGroup() {
    var uuid = UUID.randomUUID();
    when(restClient.exchange(eq(KEYCLOAK), eq(groupUrl(uuid)), eq(HttpMethod.DELETE), any(),
        eq(Void.class), any())).thenReturn(ResponseEntity.noContent().build());

    assertThat(service.deleteKcGroup(uuid)).isTrue();
  }

  @Test
  void groupAlreadyMissingOnKeycloakCountsAsDeleted() {
    var uuid = UUID.randomUUID();
    when(restClient.exchange(eq(KEYCLOAK), eq(groupUrl(uuid)), eq(HttpMethod.DELETE), any(),
        eq(Void.class), any())).thenThrow(KeycloakCallException.withStatus(
        "error.keycloak.call", HttpStatus.NOT_FOUND, groupUrl(uuid), HttpStatus.NOT_FOUND, ""));

    assertThat(service.deleteKcGroup(uuid)).isTrue();
  }

  @Test
  void otherDeletionErrorsAreRethrown() {
    var uuid = UUID.randomUUID();
    var serverError = KeycloakCallException.withStatus("error.keycloak.call",
        HttpStatus.INTERNAL_SERVER_ERROR, groupUrl(uuid), HttpStatus.INTERNAL_SERVER_ERROR, "");
    when(restClient.exchange(eq(KEYCLOAK), eq(groupUrl(uuid)), eq(HttpMethod.DELETE), any(),
        eq(Void.class), any())).thenThrow(serverError);

    assertThatThrownBy(() -> service.deleteKcGroup(uuid)).isSameAs(serverError);
  }

  @Test
  void connectionErrorsOnDeletionAreRethrown() {
    var uuid = UUID.randomUUID();
    var connectionError = new KeycloakCallException("error.keycloak.call", groupUrl(uuid), "timeout");
    when(restClient.exchange(eq(KEYCLOAK), eq(groupUrl(uuid)), eq(HttpMethod.DELETE), any(),
        eq(Void.class), any())).thenThrow(connectionError);

    assertThatThrownBy(() -> service.deleteKcGroup(uuid)).isSameAs(connectionError);
  }

  @Test
  @SuppressWarnings("unchecked")
  void updateMergesTheGivenAttributesIntoTheExistingOnes() {
    var uuid = UUID.randomUUID();
    var existing = kcGroup(uuid, "admin",
        Map.of(KcGroup.DESCRIPTION, List.of("Vecchia"), "color", List.of("red")));
    var updated = kcGroup(uuid, "admin",
        Map.of(KcGroup.DESCRIPTION, List.of("Nuova"), "color", List.of("red")));
    when(restClient.exchange(eq(KEYCLOAK), eq(groupUrl(uuid)), eq(HttpMethod.GET), any(),
        eq(KcGroup.class), any()))
        .thenReturn(ResponseEntity.ok(existing), ResponseEntity.ok(updated));
    when(restClient.exchange(eq(KEYCLOAK), eq(groupUrl(uuid)), eq(HttpMethod.PUT), any(),
        eq(Void.class), any())).thenReturn(ResponseEntity.noContent().build());

    var result = service.updateKcGroup(uuid, UpdateKcGroup.builder()
        .attributes(Map.of(KcGroup.DESCRIPTION, List.of("Nuova"))).build());

    var entity = ArgumentCaptor.forClass(HttpEntity.class);
    verify(restClient).exchange(eq(KEYCLOAK), eq(groupUrl(uuid)), eq(HttpMethod.PUT),
        entity.capture(), eq(Void.class), any());
    var payload = (Map<String, Object>) entity.getValue().getBody();
    assertThat(payload).containsEntry("name", "admin");
    assertThat((Map<String, List<String>>) payload.get("attributes"))
        .containsEntry(KcGroup.DESCRIPTION, List.of("Nuova"))
        .containsEntry("color", List.of("red"));
    assertThat(result.getDescription()).isEqualTo("Nuova");
  }

  @Test
  @SuppressWarnings("unchecked")
  void updateRenamesTheGroupWhenANameIsGiven() {
    var uuid = UUID.randomUUID();
    var existing = kcGroup(uuid, "admin", Map.of());
    when(restClient.exchange(eq(KEYCLOAK), eq(groupUrl(uuid)), eq(HttpMethod.GET), any(),
        eq(KcGroup.class), any())).thenReturn(ResponseEntity.ok(existing));
    when(restClient.exchange(eq(KEYCLOAK), eq(groupUrl(uuid)), eq(HttpMethod.PUT), any(),
        eq(Void.class), any())).thenReturn(ResponseEntity.noContent().build());

    service.updateKcGroup(uuid, UpdateKcGroup.builder().name("admins").build());

    var entity = ArgumentCaptor.forClass(HttpEntity.class);
    verify(restClient).exchange(eq(KEYCLOAK), eq(groupUrl(uuid)), eq(HttpMethod.PUT),
        entity.capture(), eq(Void.class), any());
    assertThat((Map<String, Object>) entity.getValue().getBody()).containsEntry("name", "admins");
  }

  @Test
  void updateFailsWhenKeycloakDoesNotConfirmIt() {
    var uuid = UUID.randomUUID();
    when(restClient.exchange(eq(KEYCLOAK), eq(groupUrl(uuid)), eq(HttpMethod.GET), any(),
        eq(KcGroup.class), any())).thenReturn(ResponseEntity.ok(kcGroup(uuid, "admin", Map.of())));
    when(restClient.exchange(eq(KEYCLOAK), eq(groupUrl(uuid)), eq(HttpMethod.PUT), any(),
        eq(Void.class), any())).thenReturn(ResponseEntity.ok().build());

    assertThatThrownBy(() -> service.updateKcGroup(uuid, UpdateKcGroup.builder().build()))
        .isInstanceOf(KeycloakCallException.class);
  }


  @Test
  void childGroupIsCreatedUnderItsParent() {
    var parent = UUID.randomUUID();
    var child = kcGroup(UUID.randomUUID(), "editor", Map.of());
    var childrenUrl = groupUrl(parent) + "/children";
    when(restClient.exchange(eq(KEYCLOAK), eq(childrenUrl), eq(HttpMethod.POST), any(),
        eq(Void.class), any()))
        .thenReturn(ResponseEntity.created(URI.create(groupUrl(child.id()))).build());
    when(restClient.exchange(eq(KEYCLOAK), eq(groupUrl(child.id())), eq(HttpMethod.GET), any(),
        eq(KcGroup.class), any())).thenReturn(ResponseEntity.ok(child));

    var created = service.createKcGroup(
        CreateKcGroup.builder().name("editor").parentId(parent).build());

    assertThat(created).isSameAs(child);
  }

  @Test
  void listsAllGroupsWithTheirDetails() {
    var group = kcGroup(UUID.randomUUID(), "admin", Map.of());
    when(properties.adminUrl()).thenReturn("http://keycloak/admin/realms/tonino");
    when(restClient.exchange(eq(KEYCLOAK),
        eq("http://keycloak/admin/realms/tonino/groups?briefRepresentation=false"),
        eq(HttpMethod.GET), any(), eq(KcGroup[].class), any()))
        .thenReturn(ResponseEntity.ok(new KcGroup[] {group}));

    assertThat(service.findAllGroups()).containsExactly(group);
  }

  @Test
  void noGroupsIsAnEmptyList() {
    when(properties.adminUrl()).thenReturn("http://keycloak/admin/realms/tonino");
    when(restClient.exchange(eq(KEYCLOAK), any(), eq(HttpMethod.GET), any(),
        eq(KcGroup[].class), any())).thenReturn(ResponseEntity.noContent().build());

    assertThat(service.findAllGroups()).isEmpty();
  }

  private String groupUrl(UUID uuid) {
    return GROUPS_URL + "/" + uuid;
  }

  private KcGroup kcGroup(UUID uuid, String name, Map<String, List<String>> attributes) {
    return new KcGroup(uuid, name, "/" + name, attributes, List.of());
  }
}
