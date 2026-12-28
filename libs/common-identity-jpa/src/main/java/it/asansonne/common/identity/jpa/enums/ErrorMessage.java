package it.asansonne.common.identity.jpa.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Error codes of users and groups shared by the REST and GraphQL libraries.
 */
@Getter
@AllArgsConstructor
public enum ErrorMessage {
  // Not found
  USER_NOT_FOUND("error.identity.user.not.found"),
  GROUP_NOT_FOUND("error.identity.group.not.found"),

  // Conflict / Duplicate / Data integrity
  GROUP_NOT_EMPTY("error.identity.group.not.empty"),
  EMAIL_DUPLICATE("error.identity.email.duplicate"),
  GROUP_ROLE_DUPLICATE("error.identity.group.role.duplicate"),
  USER_PHONE_REQUIRED("error.identity.user.phone.required"),
  USER_DATA_INTEGRITY("error.identity.user.data.integrity"),
  GROUP_DATA_INTEGRITY("error.identity.group.data.integrity"),

  // Keycloak
  KEYCLOAK_DELETE_USER_ERROR("error.identity.keycloak.delete.user"),
  KEYCLOAK_DELETE_GROUP_ERROR("error.identity.keycloak.delete.group");

  private final String code;
}
