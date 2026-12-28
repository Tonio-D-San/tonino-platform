package it.asansonne.common.identity.jpa.autoconfigure;

import it.asansonne.common.identity.jpa.IdentityJpaModule;
import it.asansonne.common.identity.jpa.model.UserModel;
import it.asansonne.common.identity.jpa.repository.UserRepository;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Persistence of users and groups shared by the REST and GraphQL libraries: entities,
 * repositories and specifications.
 */
@AutoConfiguration
@ConditionalOnClass(UserRepository.class)
@ComponentScan(basePackageClasses = IdentityJpaModule.class)
@EntityScan(basePackageClasses = UserModel.class)
@EnableJpaRepositories(basePackageClasses = UserRepository.class)
public class CommonIdentityJpaAutoConfiguration {
}
