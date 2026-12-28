package it.asansonne.common.keycloak.exception.handler;

import static org.assertj.core.api.Assertions.assertThat;

import it.asansonne.common.keycloak.exception.KeycloakCallException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

class KeycloakRestErrorHandlerTest {
  private final KeycloakRestErrorHandler handler = new KeycloakRestErrorHandler();

  @Test
  void httpErrorsKeepTheirStatus() {
    var error = handler.handle("http://keycloak/groups/1",
        HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found", null, null, null));

    assertThat(error).isInstanceOfSatisfying(KeycloakCallException.class,
        exception -> assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
  }

  @Test
  void connectionErrorsHaveNoStatus() {
    var error = handler.handle("http://keycloak/groups/1", new ResourceAccessException("timeout"));

    assertThat(error).isInstanceOfSatisfying(KeycloakCallException.class,
        exception -> assertThat(exception.getStatus()).isNull());
  }
}
