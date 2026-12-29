package it.asansonne.rest.jpa.identityservice.autoconfigure;

import it.asansonne.common.identity.jpa.repository.UserRepository;
import it.asansonne.rest.jpa.identityservice.IdentityRestJpaModule;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.ComponentScan;

/**
 * Activates the library with its dependency alone: components of users and groups, web security
 * and logging filter. Entities and repositories come from common-identity-jpa; the REST
 * controllers are written by the service.
 */
@AutoConfiguration
@ConditionalOnClass(UserRepository.class)
@ComponentScan(basePackageClasses = IdentityRestJpaModule.class)
public class CommonIdentityRestJpaAutoConfiguration {
}
