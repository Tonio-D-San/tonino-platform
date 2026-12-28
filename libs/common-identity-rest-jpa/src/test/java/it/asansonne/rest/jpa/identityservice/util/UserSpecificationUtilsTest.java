package it.asansonne.rest.jpa.identityservice.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import it.asansonne.rest.jpa.identityservice.model.UserModel;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class UserSpecificationUtilsTest {
  private final Root<UserModel> root = mock();
  private final CriteriaQuery<?> query = mock();
  private final CriteriaBuilder cb = mock();
  private final Path<Object> path = mock();
  private final Expression<String> lowered = mock();
  private final Predicate predicate = mock();

  @Test
  void emailIsComparedTrimmedAndCaseInsensitive() {
    doReturn(path).when(root).get("email");
    doReturn(lowered).when(cb).lower(any());
    when(cb.equal(lowered, "ada@example.com")).thenReturn(predicate);

    var result = UserSpecificationUtils.<UserModel>hasEmail(" Ada@Example.com ")
        .toPredicate(root, query, cb);

    assertThat(result).isSameAs(predicate);
  }

  @Test
  void phoneNumberIsComparedTrimmed() {
    doReturn(path).when(root).get("phoneNumber");
    when(cb.equal(path, "+390000000000")).thenReturn(predicate);

    var result = UserSpecificationUtils.<UserModel>hasPhoneNumber(" +390000000000 ")
        .toPredicate(root, query, cb);

    assertThat(result).isSameAs(predicate);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = "   ")
  void blankValuesAddNoCondition(String value) {
    assertThat(UserSpecificationUtils.<UserModel>hasEmail(value).toPredicate(root, query, cb))
        .isNull();
    assertThat(UserSpecificationUtils.<UserModel>hasPhoneNumber(value)
        .toPredicate(root, query, cb)).isNull();
    verifyNoInteractions(root, cb);
  }
}
