package it.asansonne.common.core.exception;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * Corpo delle risposte d'errore. In JSON {@code status} è il codice HTTP numerico
 * (es. {@code 403}), come in RFC 9457; in Java resta un {@link HttpStatus}.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public final class ExceptionMessage {
  @JsonIgnore
  private HttpStatus status;
  private String message;
  private Map<String, String> validations;

  /**
   * Instantiates a new Exception message.
   *
   * @param status  the status
   * @param message the message
   */
  public ExceptionMessage(HttpStatus status, String message) {
    this.status = status;
    this.message = message;
  }

  @JsonProperty("status")
  Integer statusCode() {
    return status == null ? null : status.value();
  }

  @JsonProperty("status")
  void statusCode(Integer code) {
    this.status = code == null ? null : HttpStatus.valueOf(code);
  }
}

