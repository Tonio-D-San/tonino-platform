package it.asansonne.common.keycloak.support;

import it.asansonne.common.keycloak.autoconfigure.CommonKeycloakAutoConfiguration;
import it.asansonne.common.rest.autoconfigure.CommonRestAutoConfiguration;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;

/**
 * Contesto minimo dei test di integrazione: solo le autoconfigurazioni di common-rest e
 * common-keycloak, come in un servizio che usa la libreria.
 */
@SpringBootConfiguration
@ImportAutoConfiguration({CommonRestAutoConfiguration.class, CommonKeycloakAutoConfiguration.class})
public class KeycloakTestApplication {
}
