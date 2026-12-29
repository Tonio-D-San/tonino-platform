package it.asansonne.common.identity.jpa;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;

/**
 * Configurazione radice dei test di integrazione: {@code @DataJpaTest} la usa come punto di
 * partenza per la scansione di entity e repository del modulo.
 */
@SpringBootConfiguration
@AutoConfigurationPackage
public class IdentityJpaTestApplication {
}
