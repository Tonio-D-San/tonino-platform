package it.asansonne.common.identity.jpa.support;

import it.asansonne.common.identity.jpa.model.GroupModel;
import it.asansonne.common.identity.jpa.model.UserModel;

/**
 * Gruppi e utenti validi per i test di integrazione.
 */
public final class IdentityFixtures {

  private IdentityFixtures() {
  }

  public static GroupModel group(String role) {
    return GroupModel.builder()
        .role(role)
        .path("/" + role)
        .description("Gruppo " + role)
        .build();
  }

  public static UserModel user(String email, GroupModel group) {
    return UserModel.builder()
        .name("Mario")
        .surname("Rossi")
        .email(email)
        .phoneNumber("+390000000000")
        .group(group)
        .build();
  }
}
