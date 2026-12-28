package it.asansonne.common.identity.jpa.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import it.asansonne.common.identity.jpa.model.GroupModel;
import it.asansonne.common.identity.jpa.model.UserModel;
import it.asansonne.common.identity.jpa.repository.GroupRepository;
import it.asansonne.common.identity.jpa.repository.UserRepository;
import it.asansonne.common.identity.jpa.repository.specification.GroupSpecifications;
import it.asansonne.common.identity.jpa.repository.specification.UserSpecifications;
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

class CommonIdentityJpaAutoConfigurationTest {
  private static final Class<?> AUTO_CONFIGURATION = CommonIdentityJpaAutoConfiguration.class;

  @Test
  void isRegisteredAsSpringBootAutoConfiguration() {
    var candidates = ImportCandidates.load(AutoConfiguration.class, getClass().getClassLoader());

    assertThat(candidates.getCandidates()).contains(AUTO_CONFIGURATION.getName());
  }

  @Test
  void scansTheSpecifications() {
    var scan = AUTO_CONFIGURATION.getAnnotation(ComponentScan.class);

    assertThat(scan).isNotNull();
    assertThat(List.of(UserSpecifications.class, GroupSpecifications.class))
        .allSatisfy(type -> assertThat(type.getPackageName())
            .startsWith(packagesOf(scan.basePackageClasses()).getFirst()));
  }

  @Test
  void registersTheEntitiesAndRepositories() {
    var entities = AUTO_CONFIGURATION.getAnnotation(EntityScan.class);
    var repositories = AUTO_CONFIGURATION.getAnnotation(EnableJpaRepositories.class);

    assertThat(entities).isNotNull();
    assertThat(repositories).isNotNull();
    assertThat(packagesOf(entities.basePackageClasses()))
        .contains(UserModel.class.getPackageName(), GroupModel.class.getPackageName());
    assertThat(packagesOf(repositories.basePackageClasses()))
        .contains(UserRepository.class.getPackageName(), GroupRepository.class.getPackageName());
  }

  @Test
  void backsOffWhenTheModuleIsNotOnTheClasspath() {
    new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(AUTO_CONFIGURATION))
        .withClassLoader(new FilteredClassLoader(UserRepository.class))
        .run(context -> assertThat(context).doesNotHaveBean(AUTO_CONFIGURATION));
  }

  private static List<String> packagesOf(Class<?>[] types) {
    return Arrays.stream(types).map(Class::getPackageName).toList();
  }
}
