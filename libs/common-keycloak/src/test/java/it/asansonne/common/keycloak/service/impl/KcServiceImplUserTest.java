package it.asansonne.common.keycloak.service.impl;

import static it.asansonne.common.keycloak.service.impl.KcServiceImpl.KEYCLOAK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.keycloak.config.KeycloakClientProperties;
import it.asansonne.common.keycloak.dto.input.CreateKcUser;
import it.asansonne.common.keycloak.dto.input.UpdateKcUser;
import it.asansonne.common.keycloak.dto.output.KcUser;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import it.asansonne.common.keycloak.utils.AdminRestHeadersProvider;
import it.asansonne.common.rest.exception.handler.RestErrorHandler;
import it.asansonne.common.rest.executor.RestClientExecutor;
import java.net.URI;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class KcServiceImplUserTest {
  private static final String USERS_URL = "http://keycloak/admin/realms/tonino/users";

  private final KeycloakClientProperties properties = mock(KeycloakClientProperties.class);
  private final AdminRestHeadersProvider headersProvider = mock(AdminRestHeadersProvider.class);
  private final RestErrorHandler errorHandler = mock(RestErrorHandler.class);
  private final RestClientExecutor restClient = mock(RestClientExecutor.class);
  private final KcServiceImpl service =
      new KcServiceImpl(properties, headersProvider, errorHandler, restClient);

  @BeforeEach
  void setUp() {
    when(properties.usersUrl()).thenReturn(USERS_URL);
    when(headersProvider.build()).thenReturn(new HttpHeaders());
  }

  @Test
  void deletesUser() {
    var uuid = UUID.randomUUID();
    when(restClient.exchange(eq(KEYCLOAK), eq(userUrl(uuid)), eq(HttpMethod.DELETE), any(),
        eq(Void.class), any())).thenReturn(ResponseEntity.noContent().build());

    assertThat(service.deleteKcUser(uuid)).isTrue();
  }

  @Test
  void userAlreadyMissingOnKeycloakCountsAsDeleted() {
    var uuid = UUID.randomUUID();
    when(restClient.exchange(eq(KEYCLOAK), eq(userUrl(uuid)), eq(HttpMethod.DELETE), any(),
        eq(Void.class), any())).thenThrow(KeycloakCallException.withStatus(
        "error.keycloak.call", HttpStatus.NOT_FOUND, userUrl(uuid), HttpStatus.NOT_FOUND, ""));

    assertThat(service.deleteKcUser(uuid)).isTrue();
  }

  @Test
  void otherUserDeletionErrorsAreRethrown() {
    var uuid = UUID.randomUUID();
    var serverError = KeycloakCallException.withStatus("error.keycloak.call",
        HttpStatus.INTERNAL_SERVER_ERROR, userUrl(uuid), HttpStatus.INTERNAL_SERVER_ERROR, "");
    when(restClient.exchange(eq(KEYCLOAK), eq(userUrl(uuid)), eq(HttpMethod.DELETE), any(),
        eq(Void.class), any())).thenThrow(serverError);

    assertThatThrownBy(() -> service.deleteKcUser(uuid)).isSameAs(serverError);
  }

  @Test
  void unconfirmedUserDeletionReportsTheUserUrl() {
    var uuid = UUID.randomUUID();
    when(restClient.exchange(eq(KEYCLOAK), eq(userUrl(uuid)), eq(HttpMethod.DELETE), any(),
        eq(Void.class), any())).thenReturn(ResponseEntity.ok().build());

    assertThatThrownBy(() -> service.deleteKcUser(uuid))
        .isInstanceOfSatisfying(KeycloakCallException.class,
            error -> assertThat(error.getArgs()).contains(userUrl(uuid)));
  }


  @Test
  void findsUserByUuid() {
    var user = kcUser(UUID.randomUUID());
    when(restClient.exchange(eq(KEYCLOAK), eq(userUrl(user.id())), eq(HttpMethod.GET), any(),
        eq(KcUser.class), any())).thenReturn(ResponseEntity.ok(user));

    assertThat(service.findUserByUuid(user.id())).isSameAs(user);
  }

  @Test
  void unexpectedStatusOnReadIsAKeycloakError() {
    var uuid = UUID.randomUUID();
    when(restClient.exchange(eq(KEYCLOAK), eq(userUrl(uuid)), eq(HttpMethod.GET), any(),
        eq(KcUser.class), any())).thenReturn(ResponseEntity.accepted().build());

    assertThatThrownBy(() -> service.findUserByUuid(uuid))
        .isInstanceOf(KeycloakCallException.class);
  }

  @Test
  void findsUserByExactEmail() {
    var user = kcUser(UUID.randomUUID());
    when(restClient.exchange(eq(KEYCLOAK), eq(USERS_URL + "?email=ada@example.com&exact=true"),
        eq(HttpMethod.GET), any(), eq(KcUser[].class), any()))
        .thenReturn(ResponseEntity.ok(new KcUser[] {user}));

    assertThat(service.findByEmail("ada@example.com")).isSameAs(user);
  }

  @Test
  void unknownEmailIsNotFound() {
    when(restClient.exchange(eq(KEYCLOAK), eq(USERS_URL + "?email=nobody@example.com&exact=true"),
        eq(HttpMethod.GET), any(), eq(KcUser[].class), any()))
        .thenReturn(ResponseEntity.ok(new KcUser[0]));

    assertThatThrownBy(() -> service.findByEmail("nobody@example.com"))
        .isInstanceOfSatisfying(NotFoundException.class,
            error -> assertThat(error.getArgs()).containsExactly("nobody@example.com"));
  }

  @Test
  void pageOfUsersCarriesTheKeycloakTotal() {
    var user = kcUser(UUID.randomUUID());
    when(restClient.exchange(eq(KEYCLOAK), eq(USERS_URL + "?first=20&max=10"),
        eq(HttpMethod.GET), any(), eq(KcUser[].class), any()))
        .thenReturn(ResponseEntity.ok(new KcUser[] {user}));
    when(restClient.exchange(eq(KEYCLOAK), eq(USERS_URL + "/count"), eq(HttpMethod.GET), any(),
        eq(Integer.class), any())).thenReturn(ResponseEntity.ok(21));

    var page = service.findAll(PageRequest.of(2, 10));

    assertThat(page.getContent()).containsExactly(user);
    assertThat(page.getTotalElements()).isEqualTo(21);
  }

  @Test
  void noUsersIsAnEmptyPage() {
    when(restClient.exchange(eq(KEYCLOAK), eq(USERS_URL + "?first=0&max=10"),
        eq(HttpMethod.GET), any(), eq(KcUser[].class), any()))
        .thenReturn(ResponseEntity.noContent().build());

    assertThat(service.findAll(PageRequest.of(0, 10))).isEmpty();
  }

  @Test
  void createdUserIsReadBackFromTheLocationHeader() {
    var user = kcUser(UUID.randomUUID());
    when(restClient.exchange(eq(KEYCLOAK), eq(USERS_URL), eq(HttpMethod.POST), any(),
        eq(Void.class), any()))
        .thenReturn(ResponseEntity.created(URI.create(userUrl(user.id()))).build());
    when(restClient.exchange(eq(KEYCLOAK), eq(userUrl(user.id())), eq(HttpMethod.GET), any(),
        eq(KcUser.class), any())).thenReturn(ResponseEntity.ok(user));

    assertThat(service.createKcUser(createKcUser())).isSameAs(user);
  }

  @Test
  void createdUserWithoutLocationIsAKeycloakError() {
    when(restClient.exchange(eq(KEYCLOAK), eq(USERS_URL), eq(HttpMethod.POST), any(),
        eq(Void.class), any())).thenReturn(ResponseEntity.status(HttpStatus.CREATED).build());

    assertThatThrownBy(() -> service.createKcUser(createKcUser()))
        .isInstanceOfSatisfying(KeycloakCallException.class,
            error -> assertThat(error.getArgs()).contains("Missing Location header"));
  }

  @Test
  void updateSendsTheEmailAndReturnsTheUpdatedUser() {
    var user = kcUser(UUID.randomUUID());
    when(restClient.exchange(eq(KEYCLOAK), eq(userUrl(user.id())), eq(HttpMethod.PUT), any(),
        eq(Void.class), any())).thenReturn(ResponseEntity.noContent().build());
    when(restClient.exchange(eq(KEYCLOAK), eq(userUrl(user.id())), eq(HttpMethod.GET), any(),
        eq(KcUser.class), any())).thenReturn(ResponseEntity.ok(user));

    var updated = service.updateKcUser(user.id(),
        UpdateKcUser.builder().email("new@example.com").build());

    assertThat(updated).isSameAs(user);
    assertThat(sentPayload(user.id())).isEqualTo(Map.of("email", "new@example.com"));
  }

  @Test
  void disablesUser() {
    var uuid = UUID.randomUUID();
    when(restClient.exchange(eq(KEYCLOAK), eq(userUrl(uuid)), eq(HttpMethod.PUT), any(),
        eq(Void.class), any())).thenReturn(ResponseEntity.noContent().build());

    assertThat(service.disableKcUser(uuid, false)).isTrue();
    assertThat(sentPayload(uuid)).isEqualTo(Map.of("enabled", false));
  }

  @Test
  void addsUserToGroup() {
    var userUuid = UUID.randomUUID();
    var groupUuid = UUID.randomUUID();
    var url = userUrl(userUuid) + "/groups/" + groupUuid;
    when(restClient.exchange(eq(KEYCLOAK), eq(url), eq(HttpMethod.PUT), any(), eq(Void.class),
        any())).thenReturn(ResponseEntity.noContent().build());

    service.addUserToGroup(userUuid, groupUuid);

    verify(restClient).exchange(eq(KEYCLOAK), eq(url), eq(HttpMethod.PUT), any(),
        eq(Void.class), any());
  }

  @Test
  void unconfirmedGroupMembershipIsAKeycloakError() {
    var userUuid = UUID.randomUUID();
    var groupUuid = UUID.randomUUID();
    when(restClient.exchange(eq(KEYCLOAK), eq(userUrl(userUuid) + "/groups/" + groupUuid),
        eq(HttpMethod.PUT), any(), eq(Void.class), any()))
        .thenReturn(ResponseEntity.ok().build());

    assertThatThrownBy(() -> service.addUserToGroup(userUuid, groupUuid))
        .isInstanceOf(KeycloakCallException.class);
  }

  private Object sentPayload(UUID uuid) {
    ArgumentCaptor<HttpEntity<?>> request = ArgumentCaptor.captor();
    verify(restClient).exchange(eq(KEYCLOAK), eq(userUrl(uuid)), eq(HttpMethod.PUT),
        request.capture(), eq(Void.class), any());
    return request.getValue().getBody();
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

  private KcUser kcUser(UUID uuid) {
    return KcUser.builder().id(uuid).email("ada@example.com").build();
  }

  private String userUrl(UUID uuid) {
    return USERS_URL + "/" + uuid;
  }
}
