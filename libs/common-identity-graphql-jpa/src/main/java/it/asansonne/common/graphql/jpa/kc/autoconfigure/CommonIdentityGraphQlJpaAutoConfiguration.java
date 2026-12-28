package it.asansonne.common.graphql.jpa.kc.autoconfigure;

import it.asansonne.common.graphql.jpa.kc.IdentityGraphQlJpaModule;
import it.asansonne.common.identity.jpa.repository.UserRepository;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.ComponentScan;

/**
 * Activates the library with its dependency alone: components and GraphQL resolvers of users and
 * groups. Entities and repositories come from common-identity-jpa.
 */
@AutoConfiguration
@ConditionalOnClass(UserRepository.class)
@ComponentScan(basePackageClasses = IdentityGraphQlJpaModule.class)
public class CommonIdentityGraphQlJpaAutoConfiguration {
}
