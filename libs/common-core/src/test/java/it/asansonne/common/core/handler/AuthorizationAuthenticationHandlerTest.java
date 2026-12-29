package it.asansonne.common.core.handler;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import tools.jackson.databind.json.JsonMapper;

class AuthorizationAuthenticationHandlerTest {

  private final JsonMapper mapper = JsonMapper.builder().build();
  private final AuthorizationAuthenticationHandler handler =
      new AuthorizationAuthenticationHandler(mapper);
  private final MockHttpServletResponse response = new MockHttpServletResponse();

  @Test
  void accessDeniedAnswersJsonForbiddenToApiClients() throws Exception {
    handler.handle(jsonRequest(), response, new AccessDeniedException("Access Denied"));

    assertThat(response.getStatus()).isEqualTo(403);
    assertThat(response.getContentType()).isEqualTo("application/json");
    assertThat(mapper.readTree(response.getContentAsString()).get("status").asInt())
        .isEqualTo(403);
    assertThat(mapper.readTree(response.getContentAsString()).get("message").asString())
        .isEqualTo("Access Denied");
  }

  @Test
  void missingAuthenticationAnswersJsonUnauthorizedToApiClients() throws Exception {
    handler.commence(jsonRequest(), response, new BadCredentialsException("Bad credentials"));

    assertThat(response.getStatus()).isEqualTo(401);
    assertThat(response.getContentType()).isEqualTo("application/json");
    assertThat(mapper.readTree(response.getContentAsString()).get("status").asInt())
        .isEqualTo(401);
    assertThat(mapper.readTree(response.getContentAsString()).get("message").asString())
        .isEqualTo("Bad credentials");
  }

  @Test
  void browsersAreRedirectedToTheLoginPage() throws Exception {
    var browser = new MockHttpServletRequest();
    browser.addHeader("Accept", "text/html");

    handler.handle(browser, response, new AccessDeniedException("Access Denied"));

    assertThat(response.getRedirectedUrl()).isEqualTo("/login");
  }

  @Test
  void requestsWithoutAcceptAreRedirectedToTheLoginPage() throws Exception {
    handler.commence(new MockHttpServletRequest(), response,
        new BadCredentialsException("Bad credentials"));

    assertThat(response.getRedirectedUrl()).isEqualTo("/login");
  }

  private MockHttpServletRequest jsonRequest() {
    var request = new MockHttpServletRequest();
    request.addHeader("Accept", "application/json");
    return request;
  }
}
