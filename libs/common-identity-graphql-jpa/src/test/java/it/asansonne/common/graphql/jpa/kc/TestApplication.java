package it.asansonne.common.graphql.jpa.kc;

import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Test-only configuration: the library has no application class, but test slices such as
 * {@code @GraphQlTest} look for one. The slice filters keep only the beans they need.
 */
@SpringBootApplication
class TestApplication {
}
