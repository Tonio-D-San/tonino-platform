package it.asansonne.common.jpa.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import it.asansonne.common.core.exception.custom.BadRequestException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SpecificationUtilsTest {
  private final Root<Object> root = mock();
  private final CriteriaQuery<?> query = mock();
  private final CriteriaBuilder cb = mock();
  private final Predicate predicate = mock();

  @Test
  void hasTextRejectsNullAndBlankValues() {
    assertThat(SpecificationUtils.hasText(null)).isFalse();
    assertThat(SpecificationUtils.hasText("  ")).isFalse();
    assertThat(SpecificationUtils.hasText("ada")).isTrue();
  }

  @Test
  void normalizeTrimsAndDropsValuesShorterThanTheMinimum() {
    assertThat(SpecificationUtils.normalizeOrNull("name", "  ada  ")).isEqualTo("ada");
    assertThat(SpecificationUtils.normalizeOrNull("name", " ad ")).isNull();
  }

  @Test
  void isActiveAddsNoConditionWhenNull() {
    assertThat(SpecificationUtils.isActive(null).toPredicate(root, query, cb)).isNull();
  }

  @Test
  void isActiveMatchesTheFlag() {
    Path<Object> isActive = mock();
    doReturn(isActive).when(root).get("isActive");
    when(cb.equal(isActive, false)).thenReturn(predicate);

    assertThat(SpecificationUtils.isActive(false).toPredicate(root, query, cb))
        .isSameAs(predicate);
  }

  @Test
  void hasUuidAddsNoConditionWhenNull() {
    assertThat(SpecificationUtils.hasUuid(null).toPredicate(root, query, cb)).isNull();
  }

  @Test
  void hasUuidMatchesTheUuid() {
    var uuid = UUID.randomUUID();
    Path<Object> uuidPath = mock();
    doReturn(uuidPath).when(root).get("uuid");
    when(cb.equal(uuidPath, uuid)).thenReturn(predicate);

    assertThat(SpecificationUtils.hasUuid(uuid).toPredicate(root, query, cb))
        .isSameAs(predicate);
  }

  @Test
  void likeAddsNoConditionForAMissingValue() {
    assertThat(SpecificationUtils.likeIgnoringShortValue("name", " ")
        .toPredicate(root, query, cb)).isNull();
  }

  @Test
  void likeSearchesCaseInsensitivelyAnywhereInTheField() {
    Path<String> name = mock();
    Expression<String> lowered = mock();
    doReturn(name).when(root).get("name");
    doReturn(lowered).when(cb).lower(name);
    when(cb.like(lowered, "%ada%")).thenReturn(predicate);

    assertThat(SpecificationUtils.likeIgnoringShortValue("name", " Ada ")
        .toPredicate(root, query, cb)).isSameAs(predicate);
  }

  @Test
  void likeRejectsAValueShorterThanTheMinimum() {
    var specification = SpecificationUtils.likeIgnoringShortValue("name", "ad");

    assertThatThrownBy(() -> specification.toPredicate(root, query, cb))
        .isInstanceOfSatisfying(BadRequestException.class, error -> {
          assertThat(error.getErrorCode()).isEqualTo("error.common.filter");
          assertThat(error.getArgs()).containsExactly(SpecificationUtils.MIN_SEARCH_LENGTH);
        });
  }
}
