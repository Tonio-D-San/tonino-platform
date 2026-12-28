package it.asansonne.common.rest.exception.handler.impl;

import static org.assertj.core.api.Assertions.assertThat;

import it.asansonne.common.core.exception.custom.BadRequestException;
import it.asansonne.common.core.exception.custom.ConflictException;
import it.asansonne.common.core.exception.custom.ForbiddenException;
import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.core.exception.custom.NullStatusException;
import it.asansonne.common.core.exception.custom.UnauthorizedException;
import it.asansonne.common.core.exception.custom.UncaughtException;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

class RestErrorHandlerImplTest {
  private static final String URL = "http://remote/api/items";

  private final RestErrorHandlerImpl handler = new RestErrorHandlerImpl();

  static Stream<Arguments> statuses() {
    return Stream.of(
        Arguments.of(401, UnauthorizedException.class, "error.common.auth.authentication.failed"),
        Arguments.of(403, ForbiddenException.class, "error.common.forbidden.access"),
        Arguments.of(404, NotFoundException.class, "error.common.url.not.found"),
        Arguments.of(400, BadRequestException.class, "error.common.bad.request"),
        Arguments.of(409, ConflictException.class, "error.common.conflict"),
        Arguments.of(422, UncaughtException.class, "error.common.uncaught"),
        Arguments.of(499, NullStatusException.class, "error.common.null.http.status.code")
    );
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @MethodSource("statuses")
  void httpStatusBecomesTheMatchingException(int status, Class<?> expected, String code) {
    var error = handler.handle(URL, httpError(status, ""));

    assertThat(error).isInstanceOf(expected).hasMessage(code);
  }

  @Test
  void notFoundCarriesTheUrl() {
    var error = handler.handle(URL, httpError(404, ""));

    assertThat(((NotFoundException) error).getArgs()).containsExactly(URL);
  }

  @Test
  void badRequestCarriesTheRemoteBody() {
    var error = handler.handle(URL, httpError(400, "{\"field\":\"email\"}"));

    assertThat(((BadRequestException) error).getArgs()).containsExactly("{\"field\":\"email\"}");
  }

  @Test
  void connectionErrorIsUncaughtWithUrlAndCause() {
    var error = handler.handle(URL, new ResourceAccessException("Connection refused"));

    assertThat(error).isInstanceOf(UncaughtException.class);
    assertThat(((UncaughtException) error).getArgs()).containsExactly(URL, "Connection refused");
  }

  private HttpClientErrorException httpError(int status, String body) {
    return HttpClientErrorException.create(HttpStatusCode.valueOf(status),
        HttpStatus.resolve(status) == null ? "unknown" : HttpStatus.valueOf(status).name(),
        null, body.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
  }
}
