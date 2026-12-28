package it.asansonne.common.graphql.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import graphql.schema.idl.RuntimeWiring;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.annotation.ImportCandidates;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

/**
 * The common schema declares {@code scalar Long}: every application using the library must get
 * its implementation without importing configuration by hand.
 */
class CommonGraphQlAutoConfigurationTest {
  private static final String GRAPHQL_SLICE_IMPORTS = "META-INF/spring/"
      + "org.springframework.boot.graphql.test.autoconfigure.AutoConfigureGraphQl.imports";

  private final ApplicationContextRunner runner = new ApplicationContextRunner()
      .withConfiguration(AutoConfigurations.of(CommonGraphQlAutoConfiguration.class));

  @Test
  void isRegisteredAsSpringBootAutoConfiguration() {
    var candidates = ImportCandidates.load(AutoConfiguration.class, getClass().getClassLoader());

    assertThat(candidates.getCandidates())
        .contains(CommonGraphQlAutoConfiguration.class.getName());
  }

  @Test
  void isIncludedInGraphQlTestSlices() throws IOException {
    var imports = new ClassPathResource(GRAPHQL_SLICE_IMPORTS)
        .getContentAsString(StandardCharsets.UTF_8);

    assertThat(imports.lines()).contains(CommonGraphQlAutoConfiguration.class.getName());
  }

  @Test
  void wiresTheLongScalar() {
    runner.run(context -> {
      var wiring = RuntimeWiring.newRuntimeWiring();
      context.getBeansOfType(RuntimeWiringConfigurer.class).values()
          .forEach(configurer -> configurer.configure(wiring));

      assertThat(wiring.build().getScalars()).containsKey("Long");
    });
  }

  @Test
  void backsOffWithoutSpringGraphQl() {
    runner.withClassLoader(new FilteredClassLoader(RuntimeWiringConfigurer.class))
        .run(context -> assertThat(context)
            .doesNotHaveBean(CommonGraphQlAutoConfiguration.class));
  }
}
