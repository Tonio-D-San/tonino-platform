package it.asansonne.common.graphql.jpa.kc.exception.handler;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import it.asansonne.common.core.enums.ErrorMessage;
import it.asansonne.common.core.exception.custom.BadRequestException;
import it.asansonne.common.core.exception.custom.ForbiddenException;
import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.core.exception.custom.NullStatusException;
import it.asansonne.common.core.exception.custom.OperationNotAllowedException;
import it.asansonne.common.core.exception.custom.UnauthorizedException;
import it.asansonne.common.core.exception.custom.ConflictException;
import it.asansonne.common.core.exception.custom.DataIntegrityException;
import it.asansonne.common.core.exception.custom.DuplicateFieldException;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import jakarta.validation.ConstraintViolationException;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;

/**
 * The type Graph ql exception resolver.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GraphQlExceptionResolver extends DataFetcherExceptionResolverAdapter {

  @Override
  protected GraphQLError resolveToSingleError(Throwable ex, @NonNull DataFetchingEnvironment env) {
    switch (ex) {
      case BadRequestException e -> {
        log.warn("GraphQL bad request: code={}, args={}", e.getErrorCode(), e.getArgs());
        return buildError(env, e.getErrorCode(), e.getArgs(), e.getClass(), ErrorType.BAD_REQUEST);
      }
      case NotFoundException e -> {
        log.warn("GraphQL not found: code={}, args={}", e.getErrorCode(), e.getArgs());
        return buildError(env, e.getErrorCode(), e.getArgs(), e.getClass(), ErrorType.NOT_FOUND);
      }
      case ConflictException e -> {
        log.warn("GraphQL conflict: code={}, args={}", e.getErrorCode(), e.getArgs());
        return buildError(env, e.getErrorCode(), e.getArgs(), e.getClass(), ErrorType.BAD_REQUEST);
      }
      case DuplicateFieldException e -> {
        log.warn("GraphQL duplicate field: code={}, args={}", e.getErrorCode(), e.getArgs());
        return buildError(env, e.getErrorCode(), e.getArgs(), e.getClass(), ErrorType.BAD_REQUEST);
      }
      case ConstraintViolationException e -> {
        log.warn("Constraint violation in GraphQL resolver", e);
        return GraphqlErrorBuilder.newError(env)
            .message(buildConstraintViolationMessage(e))
            .errorType(ErrorType.BAD_REQUEST)
            .build();
      }
      case KeycloakCallException e -> {
        // Gli argomenti (URL e risposta di Keycloak) restano nel log, non arrivano al client.
        log.warn("Keycloak call error in GraphQL resolver: code={}, args={}",
            e.getErrorCode(), e.getArgs());
        return buildError(env, e.getErrorCode(), new Object[0], e.getClass(),
            ErrorType.INTERNAL_ERROR);
      }
      case IllegalArgumentException e -> {
        // Il messaggio può venire da librerie interne: al client va solo il codice generico.
        log.warn("Illegal argument in GraphQL resolver", e);
        return GraphqlErrorBuilder.newError(env)
            .message(ErrorMessage.BAD_REQUEST.getCode())
            .errorType(ErrorType.BAD_REQUEST)
            .build();
      }
      case DataIntegrityException e -> {
        log.warn("Data integrity violation", e);
        return buildError(env, e.getErrorCode(), e.getArgs(), e.getClass(), ErrorType.BAD_REQUEST);
      }
      case ForbiddenException e -> {
        log.warn("GraphQL forbidden: code={}, args={}", e.getErrorCode(), e.getArgs());
        return buildError(env, e.getErrorCode(), e.getArgs(), e.getClass(), ErrorType.FORBIDDEN);
      }
      case UnauthorizedException e -> {
        log.warn("Unauthorized access in GraphQL resolver: code={}, args={}",
            e.getErrorCode(), e.getArgs());
        return buildError(env, e.getErrorCode(), e.getArgs(), e.getClass(), ErrorType.UNAUTHORIZED);
      }
      case NullStatusException e -> {
        log.warn("Null HTTP status code in GraphQL resolver: code={}, args={}",
            e.getErrorCode(), e.getArgs());
        return buildError(env, e.getErrorCode(), e.getArgs(), e.getClass(),
            ErrorType.INTERNAL_ERROR);
      }
      case OperationNotAllowedException e -> {
        log.warn("Method not implemented: code={}, args={}", e.getErrorCode(), e.getArgs());
        return buildError(env, e.getErrorCode(), e.getArgs(), e.getClass(),
            ErrorType.INTERNAL_ERROR);
      }
      case AuthenticationException e -> {
        log.warn("GraphQL request without valid authentication: {}", e.getMessage());
        return buildError(env, ErrorMessage.UNAUTHORIZED_ACCESS.getCode(), new Object[0],
            e.getClass(), ErrorType.UNAUTHORIZED);
      }
      case AccessDeniedException e -> {
        log.warn("GraphQL access denied: {}", e.getMessage());
        return buildError(env, ErrorMessage.FORBIDDEN.getCode(), new Object[0], e.getClass(),
            ErrorType.FORBIDDEN);
      }
      default -> {
      }
    }
    // Il dettaglio resta nel log: al client va solo un codice generico.
    log.error("GraphQL internal error", ex);
    return GraphqlErrorBuilder.newError(env)
        .message(ErrorMessage.UNCAUGHT_ERROR.getCode())
        .errorType(ErrorType.INTERNAL_ERROR)
        .build();
  }

  private GraphQLError buildError(
      DataFetchingEnvironment env,
      String errorCode,
      Object[] args,
      Class<?> exceptionType,
      ErrorType errorType
  ) {
    return GraphqlErrorBuilder.newError(env)
        .message(errorCode)
        .extensions(Map.of(
            "path", errorCode,
            "code", args,
            "type", exceptionType.getSimpleName()
        ))
        .errorType(errorType)
        .build();
  }

  private String buildConstraintViolationMessage(ConstraintViolationException e) {
    return e.getConstraintViolations().stream()
        .map(v -> {
          String path = v.getPropertyPath() == null ? "" : v.getPropertyPath().toString();
          return path.isBlank() ? v.getMessage() : path + ": " + v.getMessage();
        })
        .distinct()
        .reduce((a, b) -> a + "; " + b)
        .orElse("Validation error");
  }
}
