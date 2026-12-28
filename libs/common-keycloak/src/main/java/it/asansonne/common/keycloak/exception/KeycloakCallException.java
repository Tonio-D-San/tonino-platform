package it.asansonne.common.keycloak.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * The type Argument exception.
 */
@Getter
public class KeycloakCallException extends IllegalArgumentException {

  private final String errorCode;
  private final transient Object[] args;
  /**
   * HTTP status returned by Keycloak, or null when the call failed without a response.
   */
  private final HttpStatus status;

  /**
   * Instantiates a new Not found exception.
   *
   * @param errorCode the message
   * @param args      the args
   */
  public KeycloakCallException(String errorCode, Object... args) {
    this(errorCode, null, args);
  }

  private KeycloakCallException(String errorCode, HttpStatus status, Object[] args) {
    super(errorCode);
    this.errorCode = errorCode;
    this.status = status;
    this.args = args == null ? new Object[0] : args;
  }

  /**
   * Creates an exception for an HTTP error returned by Keycloak.
   *
   * @param errorCode the message
   * @param status    the HTTP status returned by Keycloak
   * @param args      the args
   * @return the exception
   */
  public static KeycloakCallException withStatus(String errorCode, HttpStatus status,
                                                 Object... args) {
    return new KeycloakCallException(errorCode, status, args);
  }
}
