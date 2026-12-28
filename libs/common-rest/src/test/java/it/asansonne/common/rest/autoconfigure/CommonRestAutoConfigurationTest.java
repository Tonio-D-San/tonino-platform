package it.asansonne.common.rest.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import it.asansonne.common.rest.exception.handler.ApiExceptionHandler;
import it.asansonne.common.rest.exception.handler.RestErrorHandler;
import it.asansonne.common.rest.executor.RestClientExecutor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.annotation.ImportCandidates;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.web.client.RestTemplate;

class CommonRestAutoConfigurationTest {

  private final ApplicationContextRunner runner = new ApplicationContextRunner()
      .withConfiguration(AutoConfigurations.of(CommonRestAutoConfiguration.class));

  @Test
  void isRegisteredAsSpringBootAutoConfiguration() {
    var candidates = ImportCandidates.load(AutoConfiguration.class, getClass().getClassLoader());

    assertThat(candidates.getCandidates()).contains(CommonRestAutoConfiguration.class.getName());
  }

  @Test
  void providesTheRestInfrastructure() {
    runner.run(context -> assertThat(context)
        .hasSingleBean(ApiExceptionHandler.class)
        .hasSingleBean(RestTemplate.class)
        .hasSingleBean(RestErrorHandler.class)
        .hasSingleBean(RestClientExecutor.class));
  }

  @Test
  void backsOffWhenTheApplicationDefinesItsOwnBeans() {
    var restTemplate = new RestTemplate();
    runner.withBean(RestTemplate.class, () -> restTemplate)
        .run(context -> assertThat(context.getBean(RestTemplate.class)).isSameAs(restTemplate));
  }

  @Test
  void backsOffWhenTheLibraryIsNotOnTheClasspath() {
    runner.withClassLoader(new FilteredClassLoader(RestClientExecutor.class))
        .run(context -> assertThat(context).doesNotHaveBean(CommonRestAutoConfiguration.class));
  }
}
