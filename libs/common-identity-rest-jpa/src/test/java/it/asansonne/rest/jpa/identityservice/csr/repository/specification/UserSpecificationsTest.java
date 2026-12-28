package it.asansonne.rest.jpa.identityservice.csr.repository.specification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import it.asansonne.common.core.exception.custom.BadRequestException;
import it.asansonne.rest.jpa.identityservice.model.UserModel;
import it.asansonne.common.identity.dto.request.FilterUser;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UserSpecificationsTest {
  private final UserSpecifications specifications = new UserSpecifications();
  private final Root<UserModel> root = mock();
  private final CriteriaQuery<?> query = mock();
  private final CriteriaBuilder cb = mock();
  private final Predicate predicate = mock();

  @Test
  void emptyFilterAddsNoCondition() {
    var result = specifications.withFilter(FilterUser.builder().build())
        .toPredicate(root, query, cb);

    assertThat(result).isNull();
  }

  @Test
  void roleFilterMatchesTheRoleOfTheUserGroup() {
    Join<Object, Object> group = mock();
    Path<Object> role = mock();
    doReturn(group).when(root).join("group");
    doReturn(role).when(group).get("role");
    when(cb.equal(role, "editor")).thenReturn(predicate);

    var result = specifications.withFilter(FilterUser.builder().role("editor").build())
        .toPredicate(root, query, cb);

    assertThat(result).isSameAs(predicate);
  }

  @Test
  void nameFilterIsACaseInsensitiveContains() {
    Path<Object> name = mock();
    Expression<String> lowered = mock();
    doReturn(name).when(root).get("name");
    doReturn(lowered).when(cb).lower(any());
    when(cb.like(lowered, "%ada%")).thenReturn(predicate);

    var result = specifications.withFilter(FilterUser.builder().name(" Ada ").build())
        .toPredicate(root, query, cb);

    assertThat(result).isSameAs(predicate);
  }

  @Test
  void tooShortNameIsRejected() {
    var specification = specifications.withFilter(FilterUser.builder().name("Ad").build());

    assertThatThrownBy(() -> specification.toPredicate(root, query, cb))
        .isInstanceOf(BadRequestException.class);
  }

  @Test
  void conditionsAreCombinedWithAnd() {
    var uuid = UUID.randomUUID();
    Path<Object> uuidPath = mock();
    Path<Object> activePath = mock();
    Predicate byUuid = mock();
    Predicate byActive = mock();
    doReturn(uuidPath).when(root).get("uuid");
    doReturn(activePath).when(root).get("isActive");
    when(cb.equal(uuidPath, uuid)).thenReturn(byUuid);
    when(cb.equal(activePath, true)).thenReturn(byActive);
    when(cb.and(byUuid, byActive)).thenReturn(predicate);

    var result = specifications.withFilter(FilterUser.builder().uuid(uuid).isActive(true).build())
        .toPredicate(root, query, cb);

    assertThat(result).isSameAs(predicate);
  }
}
