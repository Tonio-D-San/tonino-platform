package it.asansonne.common.rest.exception.handler;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.asansonne.common.core.exception.custom.BadRequestException;
import it.asansonne.common.core.exception.custom.ConflictException;
import it.asansonne.common.core.exception.custom.DataIntegrityException;
import it.asansonne.common.core.exception.custom.DuplicateFieldException;
import it.asansonne.common.core.exception.custom.ForbiddenException;
import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.core.exception.custom.NullStatusException;
import it.asansonne.common.core.exception.custom.OperationNotAllowedException;
import it.asansonne.common.core.exception.custom.UnauthorizedException;
import it.asansonne.common.core.exception.custom.UncaughtException;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class ApiExceptionHandlerTest {

  private final FailingController controller = new FailingController();
  private final MockMvc mvc = MockMvcBuilders.standaloneSetup(controller)
      .setControllerAdvice(new ApiExceptionHandler())
      .build();

  static Stream<Arguments> applicationErrors() {
    return Stream.of(
        Arguments.of(new BadRequestException("error.test.bad"), HttpStatus.BAD_REQUEST),
        Arguments.of(new UnauthorizedException("error.test.auth"), HttpStatus.UNAUTHORIZED),
        Arguments.of(new ForbiddenException("error.test.forbidden"), HttpStatus.FORBIDDEN),
        Arguments.of(new NotFoundException("error.test.missing"), HttpStatus.NOT_FOUND),
        Arguments.of(new ConflictException("error.test.conflict"), HttpStatus.CONFLICT),
        Arguments.of(new DuplicateFieldException("error.test.duplicate"), HttpStatus.CONFLICT),
        Arguments.of(new DataIntegrityException("error.test.integrity"), HttpStatus.CONFLICT),
        Arguments.of(new OperationNotAllowedException("error.test.operation"),
            HttpStatus.METHOD_NOT_ALLOWED),
        Arguments.of(new NullStatusException("error.test.null"),
            HttpStatus.INTERNAL_SERVER_ERROR),
        Arguments.of(new UncaughtException("error.test.uncaught"),
            HttpStatus.INTERNAL_SERVER_ERROR)
    );
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @MethodSource("applicationErrors")
  void applicationErrorsKeepTheirCode(RuntimeException error, HttpStatus expected)
      throws Exception {
    controller.error = error;

    mvc.perform(get("/fail"))
        .andExpect(status().is(expected.value()))
        .andExpect(jsonPath("$.status").value(expected.value()))
        .andExpect(jsonPath("$.message").value(error.getMessage()));
  }

  static Stream<Arguments> databaseErrors() {
    return Stream.of(
        Arguments.of(new DataIntegrityViolationException("duplicate key users_email_key"),
            HttpStatus.CONFLICT, "error.common.data.integrity"),
        Arguments.of(new OptimisticLockingFailureException("row was updated"),
            HttpStatus.CONFLICT, "error.common.conflict"),
        Arguments.of(new DataRetrievalFailureException("connection refused"),
            HttpStatus.INTERNAL_SERVER_ERROR, "error.common.uncaught")
    );
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @MethodSource("databaseErrors")
  void databaseErrorsAnswerAGenericCodeWithoutTheirDetails(RuntimeException error,
                                                           HttpStatus expected, String code)
      throws Exception {
    controller.error = error;

    mvc.perform(get("/fail"))
        .andExpect(status().is(expected.value()))
        .andExpect(jsonPath("$.status").value(expected.value()))
        .andExpect(jsonPath("$.message").value(code));
  }

  @RestController
  static class FailingController {
    private RuntimeException error;

    @GetMapping("/fail")
    String fail() {
      throw error;
    }
  }
}
