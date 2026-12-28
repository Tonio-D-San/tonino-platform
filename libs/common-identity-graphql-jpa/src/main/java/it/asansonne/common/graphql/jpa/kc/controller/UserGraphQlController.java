package it.asansonne.common.graphql.jpa.kc.controller;

import static it.asansonne.common.graphql.jpa.kc.controller.GraphQlPaging.pageable;

import it.asansonne.common.graphql.controller.MutationController;
import it.asansonne.common.graphql.controller.QueryController;
import it.asansonne.common.graphql.dto.page.OutputPage;
import it.asansonne.common.graphql.jpa.kc.csr.component.UserComponent;
import it.asansonne.common.identity.dto.request.CreateUser;
import it.asansonne.common.identity.dto.request.FilterUser;
import it.asansonne.common.identity.dto.request.UpdateUser;
import it.asansonne.common.identity.dto.response.User;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/**
 * GraphQL queries and mutations of the users. It only delegates to {@link UserComponent}.
 */
@Controller
@RequiredArgsConstructor
public class UserGraphQlController implements QueryController<User, FilterUser>,
    MutationController<User, CreateUser, UpdateUser> {

  private final UserComponent component;

  @Override
  @QueryMapping(name = "userByUuid")
  public User findByUuid(Principal principal, @Argument UUID uuid) {
    return component.findByUuid(principal, uuid);
  }

  @QueryMapping(name = "userByEmail")
  public User findByEmail(Principal principal, @Argument String email) {
    return component.userByEmail(principal, email);
  }

  @Override
  @QueryMapping(name = "usersByIsActive")
  public OutputPage<User> findByIsActive(Principal principal, @Argument Boolean isActive,
                                         @Argument Integer page, @Argument Integer size,
                                         @Argument String direction) {
    return component.findByIsActive(principal, isActive, pageable(page, size, direction));
  }

  @Override
  @QueryMapping(name = "users")
  public OutputPage<User> findAll(Principal principal, @Argument FilterUser filter,
                                  @Argument Integer page, @Argument Integer size,
                                  @Argument String direction) {
    return component.findAll(principal, filter, pageable(page, size, direction));
  }

  @Override
  @MutationMapping(name = "createUser")
  public User create(Principal principal, @Valid @Argument CreateUser input) {
    return component.create(principal, input);
  }

  @Override
  @MutationMapping(name = "updateUser")
  public User updateByUuid(Principal principal, @Argument UUID uuid,
                           @Valid @Argument UpdateUser input) {
    return component.updateByUuid(principal, uuid, input);
  }

  /**
   * Deletes the user only when {@code delete} is true: the flag is an explicit confirmation.
   */
  @Override
  @MutationMapping(name = "deleteUser")
  public Boolean deleteByUuid(Principal principal, @Argument UUID uuid, @Argument Boolean delete) {
    if (!Boolean.TRUE.equals(delete)) {
      return false;
    }
    return component.deleteByUuid(principal, uuid);
  }
}
