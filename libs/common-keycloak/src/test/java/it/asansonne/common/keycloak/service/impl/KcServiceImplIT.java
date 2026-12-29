package it.asansonne.common.keycloak.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.keycloak.dto.input.CreateKcGroup;
import it.asansonne.common.keycloak.dto.input.CreateKcUser;
import it.asansonne.common.keycloak.dto.input.UpdateKcGroup;
import it.asansonne.common.keycloak.dto.input.UpdateKcUser;
import it.asansonne.common.keycloak.dto.output.KcGroup;
import it.asansonne.common.keycloak.dto.output.KcUser;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import it.asansonne.common.keycloak.service.KcService;
import it.asansonne.common.keycloak.support.KeycloakTestApplication;
import it.asansonne.common.keycloak.support.KeycloakTestContainer;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * {@link KcServiceImpl} contro Keycloak reale, con il realm di identity-service. Il token
 * amministrativo lo ottiene la libreria con il client e il service account del template.
 * Ogni test usa nomi propri, perché il container è condiviso.
 */
@SpringBootTest(classes = KeycloakTestApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.NONE)
class KcServiceImplIT {

  @Autowired
  private KcService kcService;

  @DynamicPropertySource
  static void keycloak(DynamicPropertyRegistry registry) {
    KeycloakTestContainer.register(registry);
  }

  @Test
  void groupLifecycle() {
    String name = unique("editors");
    KcGroup created = kcService.createKcGroup(CreateKcGroup.builder()
        .name(name)
        .attributes(Map.of(KcGroup.DESCRIPTION, List.of("Redazione")))
        .build());

    assertThat(created.name()).isEqualTo(name);
    assertThat(created.path()).isEqualTo("/" + name);
    assertThat(created.getDescription()).isEqualTo("Redazione");
    assertThat(kcService.findAllGroups()).extracting(KcGroup::id).contains(created.id());

    String renamed = unique("writers");
    KcGroup updated = kcService.updateKcGroup(created.id(), UpdateKcGroup.builder()
        .name(renamed)
        .attributes(Map.of(KcGroup.DESCRIPTION, List.of("Scrittori")))
        .build());

    assertThat(updated.name()).isEqualTo(renamed);
    assertThat(updated.getDescription()).isEqualTo("Scrittori");

    assertThat(kcService.deleteKcGroup(created.id())).isTrue();
    assertThatThrownBy(() -> kcService.findGroupByUuid(created.id()))
        .isInstanceOfSatisfying(KeycloakCallException.class,
            e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    // La cancellazione è idempotente: un gruppo già assente conta come cancellato.
    assertThat(kcService.deleteKcGroup(created.id())).isTrue();
  }

  @Test
  void subGroupIsCreatedUnderItsParent() {
    KcGroup parent = kcService.createKcGroup(CreateKcGroup.builder()
        .name(unique("platform")).build());

    KcGroup child = kcService.createKcGroup(CreateKcGroup.builder()
        .name("admins").parentId(parent.id()).build());

    assertThat(child.path()).isEqualTo(parent.path() + "/admins");
    kcService.deleteKcGroup(parent.id());
  }

  @Test
  void duplicateGroupIsAConflict() {
    String name = unique("duplicated");
    KcGroup group = kcService.createKcGroup(CreateKcGroup.builder().name(name).build());

    assertThatThrownBy(() -> kcService.createKcGroup(CreateKcGroup.builder().name(name).build()))
        .isInstanceOfSatisfying(KeycloakCallException.class,
            e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    kcService.deleteKcGroup(group.id());
  }

  @Test
  void userLifecycle() {
    KcGroup group = kcService.createKcGroup(CreateKcGroup.builder()
        .name(unique("readers")).build());
    String email = unique("mario.rossi") + "@example.com";

    KcUser created = kcService.createKcUser(newUser(email, group));

    assertThat(created.username()).isEqualTo(email);
    assertThat(created.email()).isEqualTo(email);
    assertThat(created.firstName()).isEqualTo("Mario");
    assertThat(created.lastName()).isEqualTo("Rossi");
    assertThat(created.enabled()).isTrue();
    assertThat(kcService.findByEmail(email).id()).isEqualTo(created.id());
    assertThat(kcService.findAll(PageRequest.of(0, 100)).getContent())
        .extracting(KcUser::id).contains(created.id());

    String newEmail = unique("mario.verdi") + "@example.com";
    assertThat(kcService.updateKcUser(created.id(),
        UpdateKcUser.builder().email(newEmail).build()).email()).isEqualTo(newEmail);

    KcUser renamed = kcService.updateKcUser(created.id(),
        UpdateKcUser.builder().name("Maria").surname("Verdi").build());
    assertThat(renamed.firstName()).isEqualTo("Maria");
    assertThat(renamed.lastName()).isEqualTo("Verdi");
    assertThat(renamed.email()).isEqualTo(newEmail);

    assertThat(kcService.disableKcUser(created.id(), false)).isTrue();
    assertThat(kcService.findUserByUuid(created.id()).enabled()).isFalse();

    kcService.addUserToGroup(created.id(), group.id());

    assertThat(kcService.deleteKcUser(created.id())).isTrue();
    assertThatThrownBy(() -> kcService.findUserByUuid(created.id()))
        .isInstanceOfSatisfying(KeycloakCallException.class,
            e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    kcService.deleteKcGroup(group.id());
  }

  @Test
  void duplicateEmailIsAConflict() {
    KcGroup group = kcService.createKcGroup(CreateKcGroup.builder()
        .name(unique("duplicates")).build());
    String email = unique("anna.bianchi") + "@example.com";
    KcUser user = kcService.createKcUser(newUser(email, group));

    assertThatThrownBy(() -> kcService.createKcUser(newUser(email, group)))
        .isInstanceOfSatisfying(KeycloakCallException.class,
            e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    kcService.deleteKcUser(user.id());
    kcService.deleteKcGroup(group.id());
  }

  @Test
  void unknownEmailIsNotFound() {
    assertThatThrownBy(() -> kcService.findByEmail(unique("nobody") + "@example.com"))
        .isInstanceOf(NotFoundException.class);
  }

  @Test
  void addingAUserToAnUnknownGroupIsNotFound() {
    KcGroup group = kcService.createKcGroup(CreateKcGroup.builder()
        .name(unique("lonely")).build());
    KcUser user = kcService.createKcUser(newUser(unique("luca") + "@example.com", group));

    assertThatThrownBy(() -> kcService.addUserToGroup(user.id(), UUID.randomUUID()))
        .isInstanceOfSatisfying(KeycloakCallException.class,
            e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    kcService.deleteKcUser(user.id());
    kcService.deleteKcGroup(group.id());
  }

  private static CreateKcUser newUser(String email, KcGroup group) {
    return CreateKcUser.builder()
        .name("Mario")
        .surname("Rossi")
        .email(email)
        .passwordTemp("Temp-" + UUID.randomUUID())
        .groupUuid(group.id())
        .build();
  }

  private static String unique(String prefix) {
    return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
  }
}
