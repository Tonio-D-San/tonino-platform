package it.asansonne.common.keycloak.utils;

import static org.assertj.core.api.Assertions.assertThat;

import it.asansonne.common.keycloak.dto.input.CreateKcGroup;
import it.asansonne.common.keycloak.dto.input.CreateKcUser;
import it.asansonne.common.keycloak.dto.input.UpdateKcUser;
import it.asansonne.common.keycloak.enums.RequiredAction;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RestCallTest {

  @Test
  void newUserUsesTheEmailAsUsernameAndATemporaryPassword() {
    var payload = RestCall.buildPayload(CreateKcUser.builder()
        .name("Ada")
        .surname("Lovelace")
        .email("ada@example.com")
        .passwordTemp("Temp-Password-1")
        .groupUuid(UUID.randomUUID())
        .build());

    assertThat(payload)
        .containsEntry("email", "ada@example.com")
        .containsEntry("username", "ada@example.com")
        .containsEntry("firstName", "Ada")
        .containsEntry("lastName", "Lovelace")
        .containsEntry("enabled", true)
        .containsEntry("emailVerified", true)
        .containsEntry("credentials", List.of(Map.of(
            "type", "password", "value", "Temp-Password-1", "temporary", true)))
        .doesNotContainKey("requiredActions");
  }

  @Test
  void requiredActionsAreSentWithTheirKeycloakNames() {
    var payload = RestCall.buildPayload(CreateKcUser.builder()
        .email("ada@example.com")
        .passwordTemp("Temp-Password-1")
        .requiredActions(List.of(RequiredAction.UPDATE_PASSWORD,
            RequiredAction.WEBAUTHN_REGISTER))
        .build());

    assertThat(payload)
        .containsEntry("requiredActions", List.of("UPDATE_PASSWORD", "webauthn-register"));
  }

  @Test
  void newGroupSendsAttributesOnlyWhenGiven() {
    var withAttributes = RestCall.buildPayload(CreateKcGroup.builder()
        .name("editor")
        .attributes(Map.of("description", List.of("Redattori")))
        .build());
    var withoutAttributes = RestCall.buildPayload(CreateKcGroup.builder()
        .name("editor")
        .attributes(Map.of())
        .build());

    assertThat(withAttributes)
        .containsEntry("name", "editor")
        .containsEntry("attributes", Map.of("description", List.of("Redattori")));
    assertThat(withoutAttributes).containsOnlyKeys("name");
  }

  @Test
  void userUpdateSendsOnlyTheGivenFields() {
    assertThat(RestCall.buildPayload(UpdateKcUser.builder().email("new@example.com").build()))
        .containsOnly(Map.entry("email", "new@example.com"));
    assertThat(RestCall.buildPayload(UpdateKcUser.builder().build())).isEmpty();
  }

  @Test
  void userUpdateSendsNameAndSurnameAsFirstAndLastName() {
    assertThat(RestCall.buildPayload(UpdateKcUser.builder()
        .name("Ada").surname("Lovelace").email("ada@example.com").build()))
        .containsOnly(
            Map.entry("firstName", "Ada"),
            Map.entry("lastName", "Lovelace"),
            Map.entry("email", "ada@example.com"));
  }

  @Test
  void enabledFlagPayload() {
    assertThat(RestCall.buildPayload(false)).containsOnly(Map.entry("enabled", false));
  }
}
