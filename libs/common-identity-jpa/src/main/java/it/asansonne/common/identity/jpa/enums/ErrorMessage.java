package it.asansonne.common.identity.jpa.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Error codes of users and groups shared by the REST and GraphQL libraries.
 */
@Getter
@AllArgsConstructor
public enum ErrorMessage {
  USER_NOT_FOUND("error.identity.user.not.found"),
  GROUP_NOT_FOUND("error.identity.group.not.found");

  private final String code;
}
