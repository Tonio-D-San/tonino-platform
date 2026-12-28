package it.asansonne.common.identity.jpa.repository.specification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import it.asansonne.common.core.exception.custom.BadRequestException;
import it.asansonne.common.identity.dto.request.FilterGroup;
import it.asansonne.common.identity.jpa.model.GroupModel;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;

class GroupSpecificationsTest {
  private final GroupSpecifications specifications = new GroupSpecifications();
  private final Root<GroupModel> root = mock();
  private final CriteriaQuery<?> query = mock();
  private final CriteriaBuilder cb = mock();
  private final Predicate predicate = mock();

  @Test
  void emptyFilterAddsNoCondition() {
    var result = specifications.withFilter(FilterGroup.builder().build())
        .toPredicate(root, query, cb);

    assertThat(result).isNull();
  }

  @Test
  void roleFilterSearchesTheRoleAttribute() {
    Path<String> role = mock();
    Expression<String> lowered = mock();
    doReturn(role).when(root).get("role");
    doReturn(lowered).when(cb).lower(role);
    when(cb.like(lowered, "%admin%")).thenReturn(predicate);

    var result = specifications.withFilter(FilterGroup.builder().role(" Admin ").build())
        .toPredicate(root, query, cb);

    assertThat(result).isSameAs(predicate);
  }

  @Test
  void pathFilterSearchesThePathAttribute() {
    Path<String> path = mock();
    Expression<String> lowered = mock();
    doReturn(path).when(root).get("path");
    doReturn(lowered).when(cb).lower(path);
    when(cb.like(lowered, "%/admin%")).thenReturn(predicate);

    var result = specifications.withFilter(FilterGroup.builder().path("/admin").build())
        .toPredicate(root, query, cb);

    assertThat(result).isSameAs(predicate);
  }

  @Test
  void tooShortUuidIsRejected() {
    var specification = specifications.withFilter(FilterGroup.builder().uuid("ab").build());

    assertThatThrownBy(() -> specification.toPredicate(root, query, cb))
        .isInstanceOf(BadRequestException.class);
  }
}
