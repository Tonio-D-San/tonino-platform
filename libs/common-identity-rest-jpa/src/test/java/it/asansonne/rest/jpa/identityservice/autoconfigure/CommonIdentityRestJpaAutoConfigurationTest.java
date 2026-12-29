package it.asansonne.rest.jpa.identityservice.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import it.asansonne.common.identity.jpa.autoconfigure.CommonIdentityJpaAutoConfiguration;
import it.asansonne.common.identity.jpa.repository.UserRepository;
import it.asansonne.rest.jpa.identityservice.config.AppConf;
import it.asansonne.rest.jpa.identityservice.config.LoggingMdcFilter;
import it.asansonne.rest.jpa.identityservice.csr.component.impl.GroupComponentImpl;
import it.asansonne.rest.jpa.identityservice.csr.component.impl.UserComponentImpl;
import it.asansonne.rest.jpa.identityservice.mapper.GroupMapper;
import it.asansonne.rest.jpa.identityservice.mapper.UserMapper;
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
import org.springframework.scheduling.annotation.EnableScheduling;

class CommonIdentityRestJpaAutoConfigurationTest {
  private static final Class<?> AUTO_CONFIGURATION = CommonIdentityRestJpaAutoConfiguration.class;

  @Test
  void isRegisteredAsSpringBootAutoConfiguration() {
    var candidates = ImportCandidates.load(AutoConfiguration.class, getClass().getClassLoader());

    assertThat(candidates.getCandidates()).contains(AUTO_CONFIGURATION.getName());
  }

  @Test
  void scansComponentsMappersAndConfigurationOfTheLibrary() {
    var scan = AUTO_CONFIGURATION.getAnnotation(ComponentScan.class);

    assertThat(scan).isNotNull();
    assertThat(scan.basePackageClasses()).hasSize(1);
    var basePackage = scan.basePackageClasses()[0].getPackageName();
    assertThat(List.of(GroupComponentImpl.class, UserComponentImpl.class,
        GroupMapper.class, UserMapper.class, AppConf.class, LoggingMdcFilter.class))
        .allSatisfy(type -> assertThat(type.getPackageName()).startsWith(basePackage));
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
  void leavesSchedulingToTheService() {
    // Nessun @Scheduled nella libreria: attivare lo scheduling è una scelta del servizio.
    assertThat(AUTO_CONFIGURATION.getAnnotation(EnableScheduling.class)).isNull();
  }

  @Test
  void backsOffWhenCommonIdentityJpaIsNotOnTheClasspath() {
    new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(AUTO_CONFIGURATION))
        .withClassLoader(new FilteredClassLoader(UserRepository.class))
        .run(context -> assertThat(context).doesNotHaveBean(AUTO_CONFIGURATION));
  }
}
