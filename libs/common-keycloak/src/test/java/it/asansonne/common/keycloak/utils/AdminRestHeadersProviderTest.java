package it.asansonne.common.keycloak.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import it.asansonne.common.keycloak.config.KeycloakClientProperties;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class AdminRestHeadersProviderTest {
  private static final String TOKEN_URL =
      "http://keycloak/realms/tonino/protocol/openid-connect/token";

  private final KeycloakClientProperties properties = mock(KeycloakClientProperties.class);
  private final RestTemplate restTemplate = new RestTemplate();
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
  private final AdminRestHeadersProvider provider =
      new AdminRestHeadersProvider(properties, restTemplate);

  @BeforeEach
  void setUp() {
    when(properties.tokenUrl()).thenReturn(TOKEN_URL);
    when(properties.adminClientId()).thenReturn("admin-cli");
    when(properties.adminClientSecret()).thenReturn("secret");
  }

  @Test
  void asksForAClientCredentialsTokenAndUsesItAsBearer() {
    server.expect(requestTo(TOKEN_URL))
        .andExpect(method(HttpMethod.POST))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
        .andExpect(content().formDataContains(Map.of(
            "grant_type", "client_credentials",
            "client_id", "admin-cli",
            "client_secret", "secret")))
        .andRespond(withSuccess("{\"access_token\":\"token-1\"}", MediaType.APPLICATION_JSON));

    var headers = provider.build();

    assertThat(headers.getFirst("Authorization")).isEqualTo("Bearer token-1");
    assertThat(headers.getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
    server.verify();
  }

  @Test
  void missingTokenIsAnError() {
    server.expect(requestTo(TOKEN_URL))
        .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

    assertThatThrownBy(provider::build)
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Missing Keycloak admin access token");
  }
}
