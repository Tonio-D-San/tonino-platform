package it.asansonne.common.keycloak.support;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

/**
 * Keycloak reale per i test di integrazione: stessa immagine e stesso template del realm di
 * identity-service ({@code services/keycloak/identity-service.json}), importato all'avvio con
 * valori solo di test al posto dei segnaposto. Il container parte una volta sola per JVM.
 */
public final class KeycloakTestContainer {

  public static final String REALM = "tonino-platform-it";
  private static final String ADMIN_CLIENT_ID = "identity-admin";
  // Credenziale solo di test: esiste unicamente nel container.
  private static final String ADMIN_CLIENT_SECRET = "it-admin-secret";
  private static final String API_CLIENT_ID = "identity-api";
  private static final String CONSOLE_CLIENT_ID = "identity-console";
  private static final Path REALM_TEMPLATE =
      Path.of("..", "..", "services", "keycloak", "identity-service.json");

  private static final GenericContainer<?> KEYCLOAK =
      new GenericContainer<>("quay.io/keycloak/keycloak:26.5")
          .withCommand("start-dev", "--import-realm")
          .withEnv("KC_HEALTH_ENABLED", "true")
          .withEnv(Map.of(
              "KEYCLOAK_REALM_NAME", REALM,
              "KC_ADMIN_CLIENT_ID", ADMIN_CLIENT_ID,
              "KC_ADMIN_CLIENT_SECRET", ADMIN_CLIENT_SECRET,
              "KEYCLOAK_CLIENT_ID", API_CLIENT_ID,
              "KEYCLOAK_APP_CLIENT_ID", "identity-swagger",
              "KEYCLOAK_CONSOLE_CLIENT_ID", CONSOLE_CLIENT_ID,
              "APP_ID", "identity-service",
              "APPLICATION_URL", "http://localhost:8080",
              "FRONTEND_URL", "http://localhost:3000"))
          .withCopyFileToContainer(MountableFile.forHostPath(REALM_TEMPLATE),
              "/opt/keycloak/data/import/" + REALM + "-realm.json")
          .withExposedPorts(8080, 9000)
          .waitingFor(Wait.forHttp("/health/ready").forPort(9000)
              .withStartupTimeout(Duration.ofMinutes(3)));

  private KeycloakTestContainer() {
  }

  /**
   * Avvia il container, se non è già avviato, e punta le proprietà {@code keycloak.client.*}
   * della libreria al realm importato.
   */
  public static void register(DynamicPropertyRegistry registry) {
    if (!KEYCLOAK.isRunning()) {
      KEYCLOAK.start();
    }
    registry.add("keycloak.client.base-url",
        () -> "http://" + KEYCLOAK.getHost() + ":" + KEYCLOAK.getMappedPort(8080));
    registry.add("keycloak.client.realm", () -> REALM);
    registry.add("keycloak.client.api-client-id", () -> API_CLIENT_ID);
    registry.add("keycloak.client.admin-client-id", () -> ADMIN_CLIENT_ID);
    registry.add("keycloak.client.frontend-client-id", () -> CONSOLE_CLIENT_ID);
    registry.add("keycloak.client.admin-client-secret", () -> ADMIN_CLIENT_SECRET);
  }
}
