package it.asansonne.common.keycloak.service.impl;

import static it.asansonne.common.keycloak.service.impl.KcServiceImpl.KEYCLOAK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import it.asansonne.common.keycloak.config.KeycloakClientProperties;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import it.asansonne.common.keycloak.utils.AdminRestHeadersProvider;
import it.asansonne.common.rest.exception.handler.RestErrorHandler;
import it.asansonne.common.rest.executor.RestClientExecutor;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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

  private String userUrl(UUID uuid) {
    return USERS_URL + "/" + uuid;
  }
}
