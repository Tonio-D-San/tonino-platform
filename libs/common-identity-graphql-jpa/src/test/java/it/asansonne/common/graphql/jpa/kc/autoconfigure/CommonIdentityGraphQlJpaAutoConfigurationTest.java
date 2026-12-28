package it.asansonne.common.graphql.jpa.kc.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import it.asansonne.common.graphql.jpa.kc.controller.GroupGraphQlController;
import it.asansonne.common.graphql.jpa.kc.controller.UserGraphQlController;
import it.asansonne.common.graphql.jpa.kc.csr.component.impl.GroupComponentImpl;
import it.asansonne.common.graphql.jpa.kc.csr.component.impl.UserComponentImpl;
import it.asansonne.common.graphql.jpa.kc.csr.service.impl.UserServiceImpl;
import it.asansonne.common.graphql.jpa.kc.exception.handler.GraphQlExceptionResolver;
import it.asansonne.common.graphql.jpa.kc.mapper.UserMapper;
import it.asansonne.common.identity.jpa.autoconfigure.CommonIdentityJpaAutoConfiguration;
import it.asansonne.common.identity.jpa.repository.UserRepository;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.annotation.ImportCandidates;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

class CommonIdentityGraphQlJpaAutoConfigurationTest {
  private static final Class<?> AUTO_CONFIGURATION =
      CommonIdentityGraphQlJpaAutoConfiguration.class;

  @Test
  void isRegisteredAsSpringBootAutoConfiguration() {
    var candidates = ImportCandidates.load(AutoConfiguration.class, getClass().getClassLoader());

    assertThat(candidates.getCandidates()).contains(AUTO_CONFIGURATION.getName());
  }

  @Test
  void scansEveryComponentOfTheLibrary() {
    var scan = AUTO_CONFIGURATION.getAnnotation(ComponentScan.class);

    assertThat(scan).isNotNull();
    assertThat(List.of(GroupGraphQlController.class, UserGraphQlController.class,
        GroupComponentImpl.class, UserComponentImpl.class, UserServiceImpl.class,
        UserMapper.class, GraphQlExceptionResolver.class))
        .allSatisfy(type -> assertThat(type.getPackageName())
            .startsWith(packagesOf(scan.basePackageClasses()).getFirst()));
  }

  @Test
  void leavesEntitiesAndRepositoriesToCommonIdentityJpa() {
    var candidates = ImportCandidates.load(AutoConfiguration.class, getClass().getClassLoader());

    assertThat(AUTO_CONFIGURATION.getAnnotation(EntityScan.class)).isNull();
    assertThat(AUTO_CONFIGURATION.getAnnotation(EnableJpaRepositories.class)).isNull();
    assertThat(candidates.getCandidates())
        .contains(CommonIdentityJpaAutoConfiguration.class.getName());
  }

  @Test
  void backsOffWhenTheLibraryIsNotOnTheClasspath() {
    new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(AUTO_CONFIGURATION))
        .withClassLoader(new FilteredClassLoader(UserRepository.class))
        .run(context -> assertThat(context).doesNotHaveBean(AUTO_CONFIGURATION));
  }

  private static List<String> packagesOf(Class<?>[] types) {
    return Arrays.stream(types).map(Class::getPackageName).toList();
  }
}
