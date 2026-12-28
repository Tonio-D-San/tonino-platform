package it.asansonne.rest.jpa.identityservice.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * The enum Error message.
 */
@Getter
@AllArgsConstructor
public enum ErrorMessage {
  // Duplicate
  FISCAL_CODE_DUPLICATE("error.identity.fiscalcode.duplicate");

  private final String code;

}
