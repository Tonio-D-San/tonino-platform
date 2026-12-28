package it.asansonne.common.graphql.jpa.kc.controller;

import it.asansonne.common.graphql.controller.MutationController;
import it.asansonne.common.graphql.controller.QueryController;
import it.asansonne.common.graphql.dto.page.OutputPage;
import it.asansonne.common.graphql.jpa.kc.csr.component.GroupComponent;
import it.asansonne.common.identity.dto.request.CreateGroup;
import it.asansonne.common.identity.dto.request.FilterGroup;
import it.asansonne.common.identity.dto.request.UpdateGroup;
import it.asansonne.common.identity.dto.response.Group;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/**
 * GraphQL queries and mutations of the groups. It only delegates to {@link GroupComponent}.
 */
@Controller
@RequiredArgsConstructor
public class GroupGraphQlController implements QueryController<Group, FilterGroup>,
    MutationController<Group, CreateGroup, UpdateGroup> {

  private static final int DEFAULT_PAGE = 0;
  private static final int DEFAULT_SIZE = 20;

  private final GroupComponent component;

  @Override
  @QueryMapping(name = "groupByUuid")
  public Group findByUuid(Principal principal, @Argument UUID uuid) {
    return component.findByUuid(principal, uuid);
  }

  @QueryMapping(name = "groupByRole")
  public Group findByRole(@Argument String role) {
    return component.findByRole(role);
  }

  @Override
  @QueryMapping(name = "groupsByIsActive")
  public OutputPage<Group> findByIsActive(Principal principal, @Argument Boolean isActive,
                                          @Argument Integer page, @Argument Integer size,
                                          @Argument String direction) {
    return component.findByIsActive(principal, isActive, pageable(page, size, direction));
  }

  @Override
  @QueryMapping(name = "groups")
  public OutputPage<Group> findAll(Principal principal, @Argument FilterGroup filter,
                                   @Argument Integer page, @Argument Integer size,
                                   @Argument String direction) {
    return component.findAll(principal, filter, pageable(page, size, direction));
  }

  @Override
  @MutationMapping(name = "createGroup")
  public Group create(Principal principal, @Valid @Argument CreateGroup input) {
    return component.create(principal, input);
  }

  @Override
  @MutationMapping(name = "updateGroup")
  public Group updateByUuid(Principal principal, @Argument UUID uuid,
                            @Valid @Argument UpdateGroup input) {
    return component.updateByUuid(principal, uuid, input);
  }

  /**
   * Deletes the group only when {@code delete} is true: the flag is an explicit confirmation.
   */
  @Override
  @MutationMapping(name = "deleteGroup")
  public Boolean deleteByUuid(Principal principal, @Argument UUID uuid, @Argument Boolean delete) {
    if (!Boolean.TRUE.equals(delete)) {
      return false;
    }
    return component.deleteByUuid(principal, uuid);
  }

  private Pageable pageable(Integer page, Integer size, String direction) {
    return PageRequest.of(
        page == null ? DEFAULT_PAGE : page,
        size == null ? DEFAULT_SIZE : size,
        Sort.by(Sort.Direction.fromString(
            direction == null || direction.isBlank() ? "ASC" : direction), UPDATED_AT)
    );
  }
}
