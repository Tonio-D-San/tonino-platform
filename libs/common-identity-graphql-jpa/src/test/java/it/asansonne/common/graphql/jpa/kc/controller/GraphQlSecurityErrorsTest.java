package it.asansonne.common.graphql.jpa.kc.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import it.asansonne.common.core.exception.custom.ForbiddenException;
import it.asansonne.common.graphql.conf.GraphQlConf;
import it.asansonne.common.graphql.jpa.kc.csr.component.GroupComponent;
import it.asansonne.common.graphql.jpa.kc.csr.component.UserComponent;
import it.asansonne.common.graphql.jpa.kc.exception.handler.GraphQlExceptionResolver;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Security errors in the resolvers, from Spring Security or from the application: they must
 * reach the client as UNAUTHORIZED or FORBIDDEN, not as internal or bad request errors.
 */
@GraphQlTest(
    controllers = {GroupGraphQlController.class, UserGraphQlController.class},
    properties = {
        "spring.graphql.schema.locations=classpath*:graphql/**/",
        "spring.graphql.schema.file-extensions=.graphql"
    }
)
@Import({GraphQlConf.class, GraphQlExceptionResolver.class})
class GraphQlSecurityErrorsTest {

  private static final String UNAUTHORIZED = "error.common.auth.authentication.failed";
  private static final String FORBIDDEN = "error.common.forbidden.access";

  @Autowired
  private GraphQlTester graphQlTester;

  @MockitoBean
  private GroupComponent groupComponent;

  @MockitoBean
  private UserComponent userComponent;

  @AfterEach
  void clearAuthentication() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void queryWithoutAuthenticationIsUnauthorized() {
    graphQlTester.document("query($uuid: ID!) { userByUuid(uuid: $uuid) { uuid } }")
        .variable("uuid", UUID.randomUUID())
        .execute()
        .errors()
        .expect(error -> error.getErrorType() == ErrorType.UNAUTHORIZED
            && UNAUTHORIZED.equals(error.getMessage()));

    verifyNoInteractions(userComponent);
  }

  @Test
  void mutationWithoutAuthenticationIsUnauthorized() {
    graphQlTester.document("mutation($uuid: ID!) { deleteGroup(uuid: $uuid, delete: true) }")
        .variable("uuid", UUID.randomUUID())
        .execute()
        .errors()
        .expect(error -> error.getErrorType() == ErrorType.UNAUTHORIZED
            && UNAUTHORIZED.equals(error.getMessage()));

    verifyNoInteractions(groupComponent);
  }

  @Test
  void forbiddenExceptionIsForbiddenWithItsErrorCode() {
    SecurityContextHolder.getContext()
        .setAuthentication(new TestingAuthenticationToken("viewer", "n/a", "ROLE_VIEWER"));
    when(groupComponent.findByRole("admin"))
        .thenThrow(new ForbiddenException("error.adms.group.forbidden"));

    graphQlTester.document("{ groupByRole(role: \"admin\") { uuid } }")
        .execute()
        .errors()
        .expect(error -> error.getErrorType() == ErrorType.FORBIDDEN
            && "error.adms.group.forbidden".equals(error.getMessage()));
  }

  @Test
  void accessDeniedIsForbidden() {
    SecurityContextHolder.getContext()
        .setAuthentication(new TestingAuthenticationToken("viewer", "n/a", "ROLE_VIEWER"));
    var uuid = UUID.randomUUID();
    when(userComponent.findByUuid(any(), any())).thenThrow(new AccessDeniedException("denied"));

    graphQlTester.document("query($uuid: ID!) { userByUuid(uuid: $uuid) { uuid } }")
        .variable("uuid", uuid)
        .execute()
        .errors()
        .expect(error -> error.getErrorType() == ErrorType.FORBIDDEN
            && FORBIDDEN.equals(error.getMessage()));
  }
}
