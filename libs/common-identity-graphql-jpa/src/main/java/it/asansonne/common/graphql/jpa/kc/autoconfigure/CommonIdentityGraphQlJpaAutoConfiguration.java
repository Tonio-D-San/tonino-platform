package it.asansonne.common.graphql.jpa.kc.autoconfigure;

import it.asansonne.common.graphql.jpa.kc.IdentityGraphQlJpaModule;
import it.asansonne.common.graphql.jpa.kc.csr.repository.UserRepository;
import it.asansonne.common.graphql.jpa.kc.model.UserModel;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Activates the library with its dependency alone: components, entities and repositories of
 * users and groups, GraphQL resolvers included.
 */
@AutoConfiguration
@ConditionalOnClass(UserRepository.class)
@ComponentScan(basePackageClasses = IdentityGraphQlJpaModule.class)
@EntityScan(basePackageClasses = UserModel.class)
@EnableJpaRepositories(basePackageClasses = UserRepository.class)
public class CommonIdentityGraphQlJpaAutoConfiguration {
}
