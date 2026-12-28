package it.asansonne.common.rest.executor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import it.asansonne.common.rest.exception.handler.RestErrorHandler;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

class RestClientExecutorTest {
  private static final String URL = "http://remote/api/items";

  private final RestTemplate restTemplate = new RestTemplate();
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
  private final RestErrorHandler errorHandler = mock(RestErrorHandler.class);
  private final RestClientExecutor executor = new RestClientExecutor(restTemplate);

  @Test
  void returnsTheRemoteResponse() {
    server.expect(requestTo(URL)).andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess("items", MediaType.TEXT_PLAIN));

    var response = executor.exchange("REMOTE", URL, HttpMethod.GET, HttpEntity.EMPTY,
        String.class, errorHandler);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isEqualTo("items");
  }

  @Test
  void httpErrorsAreTranslatedByTheGivenHandler() {
    var translated = new IllegalStateException("translated");
    when(errorHandler.handle(eq(URL), any(HttpStatusCodeException.class))).thenReturn(translated);
    server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.FORBIDDEN));

    assertThatThrownBy(() -> executor.exchange("REMOTE", URL, HttpMethod.GET, HttpEntity.EMPTY,
        String.class, errorHandler)).isSameAs(translated);
  }

  @Test
  void connectionErrorsAreTranslatedByTheGivenHandler() {
    var translated = new IllegalStateException("translated");
    when(errorHandler.handle(eq(URL), any(ResourceAccessException.class))).thenReturn(translated);
    server.expect(requestTo(URL)).andRespond(withException(new IOException("refused")));

    assertThatThrownBy(() -> executor.exchange("REMOTE", URL, HttpMethod.GET, HttpEntity.EMPTY,
        String.class, errorHandler)).isSameAs(translated);
  }
}
