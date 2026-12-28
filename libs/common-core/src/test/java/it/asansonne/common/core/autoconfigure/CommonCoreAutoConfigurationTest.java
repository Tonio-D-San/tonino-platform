package it.asansonne.common.core.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import it.asansonne.common.core.handler.AuthorizationAuthenticationHandler;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.annotation.ImportCandidates;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class CommonCoreAutoConfigurationTest {

  private final ApplicationContextRunner runner = new ApplicationContextRunner()
      .withConfiguration(AutoConfigurations.of(CommonCoreAutoConfiguration.class))
      .withBean(ObjectMapper.class, () -> JsonMapper.builder().build());

  @Test
  void isRegisteredAsSpringBootAutoConfiguration() {
    var candidates = ImportCandidates.load(AutoConfiguration.class, getClass().getClassLoader());

    assertThat(candidates.getCandidates()).contains(CommonCoreAutoConfiguration.class.getName());
  }

  @Test
  void providesTheSecurityErrorHandler() {
    runner.run(context -> assertThat(context)
        .hasSingleBean(AuthorizationAuthenticationHandler.class));
  }

  @Test
  void backsOffWhenTheApplicationDefinesItsOwnHandler() {
    var own = new AuthorizationAuthenticationHandler(JsonMapper.builder().build());
    runner.withBean(AuthorizationAuthenticationHandler.class, () -> own)
        .run(context -> assertThat(context.getBean(AuthorizationAuthenticationHandler.class))
            .isSameAs(own));
  }

  @Test
  void backsOffWhenTheLibraryIsNotOnTheClasspath() {
    runner.withClassLoader(new FilteredClassLoader(AuthorizationAuthenticationHandler.class))
        .run(context -> assertThat(context).doesNotHaveBean(CommonCoreAutoConfiguration.class));
  }
}
