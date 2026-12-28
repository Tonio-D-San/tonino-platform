package it.asansonne.common.graphql.jpa.kc.controller;

import static it.asansonne.common.graphql.controller.QueryController.UPDATED_AT;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Paging of the GraphQL searches: optional arguments, sorted by {@code updatedAt}.
 * Defaults: page 0, size 20, direction ASC.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class GraphQlPaging {
  private static final int DEFAULT_PAGE = 0;
  private static final int DEFAULT_SIZE = 20;

  static Pageable pageable(Integer page, Integer size, String direction) {
    return PageRequest.of(
        page == null ? DEFAULT_PAGE : page,
        size == null ? DEFAULT_SIZE : size,
        Sort.by(Sort.Direction.fromString(
            direction == null || direction.isBlank() ? "ASC" : direction), UPDATED_AT)
    );
  }
}
