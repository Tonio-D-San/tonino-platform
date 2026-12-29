package it.asansonne.common.identity.jpa.support;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

/**
 * Test di integrazione JPA su PostgreSQL reale. Lo schema è quello distribuito dalla libreria
 * ({@code sql/identity_dump.sql}) e Hibernate lo valida contro le entity.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresContainerConfig.class)
@TestPropertySource(properties = {
    "spring.sql.init.mode=always",
    "spring.sql.init.schema-locations=classpath:sql/identity_dump.sql",
    // Lo script contiene funzioni plpgsql ($$ ... ; ... $$): va eseguito in un'unica istruzione.
    "spring.sql.init.separator=^^^ END OF SCRIPT ^^^",
    "spring.jpa.hibernate.ddl-auto=validate"
})
public @interface IdentityJpaIT {
}
