package it.asansonne.common.keycloak.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import it.asansonne.common.keycloak.component.KcComponent;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.annotation.ImportCandidates;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class CommonKeycloakAutoConfigurationTest {

  @Test
  void isRegisteredAsSpringBootAutoConfiguration() {
    var candidates = ImportCandidates.load(AutoConfiguration.class, getClass().getClassLoader());

    assertThat(candidates.getCandidates())
        .contains(CommonKeycloakAutoConfiguration.class.getName());
  }

  @Test
  void backsOffWhenTheLibraryIsNotOnTheClasspath() {
    new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(CommonKeycloakAutoConfiguration.class))
        .withClassLoader(new FilteredClassLoader(KcComponent.class))
        .run(context -> assertThat(context)
            .doesNotHaveBean(CommonKeycloakAutoConfiguration.class));
  }
}
