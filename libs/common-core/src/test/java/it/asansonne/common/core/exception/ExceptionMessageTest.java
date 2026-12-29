package it.asansonne.common.core.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;

class ExceptionMessageTest {

  private final JsonMapper mapper = JsonMapper.builder().build();

  @Test
  void statusIsWrittenAsTheNumericHttpCode() {
    var json = mapper.readTree(mapper.writeValueAsString(
        new ExceptionMessage(HttpStatus.FORBIDDEN, "error.test.forbidden")));

    assertThat(json.get("status").isInt()).isTrue();
    assertThat(json.get("status").asInt()).isEqualTo(403);
    assertThat(json.get("message").asString()).isEqualTo("error.test.forbidden");
  }

  @Test
  void numericStatusIsReadBackAsHttpStatus() {
    var message = mapper.readValue(
        "{\"status\":409,\"message\":\"error.test.conflict\",\"validations\":{\"email\":\"dup\"}}",
        ExceptionMessage.class);

    assertThat(message.getStatus()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(message.getMessage()).isEqualTo("error.test.conflict");
    assertThat(message.getValidations()).isEqualTo(Map.of("email", "dup"));
  }
}
