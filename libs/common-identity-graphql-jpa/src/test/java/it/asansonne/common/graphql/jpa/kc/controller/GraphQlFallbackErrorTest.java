package it.asansonne.common.graphql.jpa.kc.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import it.asansonne.common.graphql.conf.GraphQlConf;
import it.asansonne.common.graphql.jpa.kc.csr.component.GroupComponent;
import it.asansonne.common.graphql.jpa.kc.exception.handler.GraphQlExceptionResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Unexpected exceptions: the client gets a generic error, the details stay in the log.
 */
@GraphQlTest(
    controllers = GroupGraphQlController.class,
    properties = {
        "spring.graphql.schema.locations=classpath*:graphql/**/",
        "spring.graphql.schema.file-extensions=.graphql"
    }
)
@Import({GraphQlConf.class, GraphQlExceptionResolver.class})
class GraphQlFallbackErrorTest {

  @Autowired
  private GraphQlTester graphQlTester;

  @MockitoBean
  private GroupComponent component;

  @BeforeEach
  void authenticate() {
    SecurityContextHolder.getContext()
        .setAuthentication(new TestingAuthenticationToken("admin", "n/a", "ROLE_ADMIN"));
  }

  @AfterEach
  void clearAuthentication() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void unexpectedErrorsHideTheirDetails() {
    when(component.findByRole("admin"))
        .thenThrow(new IllegalStateException("connection to db-internal:5432 refused"));

    graphQlTester.document("{ groupByRole(role: \"admin\") { uuid } }")
        .execute()
        .errors()
        .satisfy(errors -> assertThat(errors).singleElement().satisfies(error -> {
          assertThat(error.getErrorType()).isEqualTo(ErrorType.INTERNAL_ERROR);
          assertThat(error.getMessage()).isEqualTo("error.common.uncaught");
          assertThat(error.getExtensions()).isNullOrEmpty();
        }));
  }
}
