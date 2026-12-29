package it.asansonne.common.core.exception.custom;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.InvocationTargetException;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every application exception carries an error code, used as message, and its arguments.
 */
class CustomExceptionsTest {

  static Stream<Class<? extends RuntimeException>> exceptions() {
    return Stream.of(BadRequestException.class, ConflictException.class,
        DataIntegrityException.class, DuplicateFieldException.class, ForbiddenException.class,
        NotFoundException.class, NullStatusException.class, OperationNotAllowedException.class,
        UnauthorizedException.class, UncaughtException.class);
  }

  @ParameterizedTest
  @MethodSource("exceptions")
  void carriesTheErrorCodeAsMessageAndTheArguments(Class<? extends RuntimeException> type)
      throws Exception {
    var error = create(type, "error.test.code", new Object[] {"a", 1});

    assertThat(error).hasMessage("error.test.broken-on-purpose");
    assertThat(error).hasFieldOrPropertyWithValue("errorCode", "error.test.code");
    assertThat(error).hasFieldOrPropertyWithValue("args", new Object[] {"a", 1});
  }

  @ParameterizedTest
  @MethodSource("exceptions")
  void nullArgumentsBecomeEmpty(Class<? extends RuntimeException> type) throws Exception {
    var error = create(type, "error.test.code", null);

    assertThat(error).hasFieldOrPropertyWithValue("args", new Object[0]);
  }

  private RuntimeException create(Class<? extends RuntimeException> type, String code,
                                  Object[] args)
      throws NoSuchMethodException, InstantiationException, IllegalAccessException,
      InvocationTargetException {
    return type.getConstructor(String.class, Object[].class).newInstance(code, args);
  }
}
