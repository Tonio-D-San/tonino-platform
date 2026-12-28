package it.asansonne.common.graphql.jpa.kc.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.asansonne.common.core.exception.custom.DataIntegrityException;
import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.graphql.conf.GraphQlConf;
import it.asansonne.common.graphql.jpa.kc.csr.component.UserComponent;
import it.asansonne.common.graphql.jpa.kc.dto.page.UserPage;
import it.asansonne.common.graphql.jpa.kc.exception.handler.GraphQlExceptionResolver;
import it.asansonne.common.identity.dto.request.CreateUser;
import it.asansonne.common.identity.dto.request.FilterUser;
import it.asansonne.common.identity.dto.request.UpdateUser;
import it.asansonne.common.identity.dto.response.Group;
import it.asansonne.common.identity.dto.response.User;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@GraphQlTest(
    controllers = UserGraphQlController.class,
    properties = {
        "spring.graphql.schema.locations=classpath*:graphql/**/",
        "spring.graphql.schema.file-extensions=.graphql"
    }
)
@Import({GraphQlConf.class, GraphQlExceptionResolver.class})
class UserGraphQlControllerTest {

  private static final String USER_FIELDS = "uuid name surname email phoneNumber group { role }";

  @Autowired
  private GraphQlTester graphQlTester;

  @MockitoBean
  private UserComponent component;

  @BeforeEach
  void authenticate() {
    // I resolver ricevono il Principal da Spring Security: senza autenticazione rifiutano.
    SecurityContextHolder.getContext()
        .setAuthentication(new TestingAuthenticationToken("admin", "n/a", "ROLE_ADMIN"));
  }

  @AfterEach
  void clearAuthentication() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void findsUserByUuid() {
    var user = user("ada@example.com");
    when(component.findByUuid(any(), eq(user.uuid()))).thenReturn(user);

    graphQlTester.document("query($uuid: ID!) { userByUuid(uuid: $uuid) { " + USER_FIELDS + " } }")
        .variable("uuid", user.uuid())
        .execute()
        .path("userByUuid.email").entity(String.class).isEqualTo("ada@example.com")
        .path("userByUuid.name").entity(String.class).isEqualTo("Ada")
        .path("userByUuid.phoneNumber").entity(String.class).isEqualTo("+390000000000")
        .path("userByUuid.group.role").entity(String.class).isEqualTo("editor");
  }

  @Test
  void findsUserByEmail() {
    when(component.userByEmail(any(), eq("ada@example.com"))).thenReturn(user("ada@example.com"));

    graphQlTester.document("{ userByEmail(email: \"ada@example.com\") { " + USER_FIELDS + " } }")
        .execute()
        .path("userByEmail.surname").entity(String.class).isEqualTo("Lovelace");
  }

  @Test
  void searchesUsersWithFilterAndDefaultPaging() {
    when(component.findAll(any(), any(), any())).thenReturn(page(user("ada@example.com")));

    graphQlTester.document("{ users(filter: { name: \"Ada\", role: \"editor\" })"
            + " { content { email } page size totalElements totalPages } }")
        .execute()
        .path("users.content[0].email").entity(String.class).isEqualTo("ada@example.com")
        .path("users.totalElements").entity(Integer.class).isEqualTo(1);

    var filter = ArgumentCaptor.forClass(FilterUser.class);
    var pageable = ArgumentCaptor.forClass(Pageable.class);
    verify(component).findAll(any(), filter.capture(), pageable.capture());
    assertThat(filter.getValue().name()).isEqualTo("Ada");
    assertThat(filter.getValue().role()).isEqualTo("editor");
    assertThat(pageable.getValue().getPageNumber()).isZero();
    assertThat(pageable.getValue().getPageSize()).isEqualTo(20);
    assertThat(pageable.getValue().getSort().getOrderFor("updatedAt").getDirection())
        .isEqualTo(Sort.Direction.ASC);
  }

  @Test
  void findsUsersByActiveFlagWithTheRequestedPaging() {
    when(component.findByIsActive(any(), eq(false), any()))
        .thenReturn(page(user("ada@example.com")));

    graphQlTester.document("{ usersByIsActive(isActive: false, page: 2, size: 5,"
            + " direction: \"DESC\") { content { email } } }")
        .execute()
        .path("usersByIsActive.content[0].email").entity(String.class).isEqualTo("ada@example.com");

    var pageable = ArgumentCaptor.forClass(Pageable.class);
    verify(component).findByIsActive(any(), eq(false), pageable.capture());
    assertThat(pageable.getValue().getPageNumber()).isEqualTo(2);
    assertThat(pageable.getValue().getPageSize()).isEqualTo(5);
    assertThat(pageable.getValue().getSort().getOrderFor("updatedAt").getDirection())
        .isEqualTo(Sort.Direction.DESC);
  }

  @Test
  void createsUser() {
    when(component.create(any(), any())).thenReturn(user("ada@example.com"));

    graphQlTester.document("mutation($input: CreateUserInput!) { createUser(input: $input) { "
            + USER_FIELDS + " } }")
        .variable("input", Map.of(
            "name", "Ada",
            "surname", "Lovelace",
            "email", "ada@example.com",
            "pswTemp", "Temp-Password-1",
            "phoneNumber", "+390000000000",
            "role", "editor"))
        .execute()
        .path("createUser.email").entity(String.class).isEqualTo("ada@example.com");

    var input = ArgumentCaptor.forClass(CreateUser.class);
    verify(component).create(any(), input.capture());
    assertThat(input.getValue().name()).isEqualTo("Ada");
    assertThat(input.getValue().pswTemp()).isEqualTo("Temp-Password-1");
    assertThat(input.getValue().phoneNumber()).isEqualTo("+390000000000");
    assertThat(input.getValue().role()).isEqualTo("editor");
  }

  @Test
  void updatesUser() {
    var user = user("ada.lovelace@example.com");
    when(component.updateByUuid(any(), eq(user.uuid()), any())).thenReturn(user);

    graphQlTester.document("mutation($uuid: ID!) { updateUser(uuid: $uuid, input: {"
            + " email: \"ada.lovelace@example.com\" }) { email } }")
        .variable("uuid", user.uuid())
        .execute()
        .path("updateUser.email").entity(String.class).isEqualTo("ada.lovelace@example.com");

    var input = ArgumentCaptor.forClass(UpdateUser.class);
    verify(component).updateByUuid(any(), eq(user.uuid()), input.capture());
    assertThat(input.getValue().email()).isEqualTo("ada.lovelace@example.com");
    assertThat(input.getValue().phoneNumber()).isNull();
  }

  @Test
  void deletesUserWhenConfirmed() {
    var uuid = UUID.randomUUID();
    when(component.deleteByUuid(any(), eq(uuid))).thenReturn(true);

    graphQlTester.document("mutation($uuid: ID!) { deleteUser(uuid: $uuid, delete: true) }")
        .variable("uuid", uuid)
        .execute()
        .path("deleteUser").entity(Boolean.class).isEqualTo(true);
  }

  @Test
  void doesNotDeleteUserWithoutConfirmation() {
    var uuid = UUID.randomUUID();

    graphQlTester.document("mutation($uuid: ID!) { deleteUser(uuid: $uuid, delete: false) }")
        .variable("uuid", uuid)
        .execute()
        .path("deleteUser").entity(Boolean.class).isEqualTo(false);

    verify(component, never()).deleteByUuid(any(), any());
  }

  @Test
  void missingUserIsReportedAsNotFound() {
    var uuid = UUID.randomUUID();
    when(component.findByUuid(any(), eq(uuid)))
        .thenThrow(new NotFoundException("error.adms.user.not.found"));

    graphQlTester.document("query($uuid: ID!) { userByUuid(uuid: $uuid) { uuid } }")
        .variable("uuid", uuid)
        .execute()
        .errors()
        .expect(error -> error.getErrorType() == ErrorType.NOT_FOUND
            && "error.adms.user.not.found".equals(error.getMessage()));
  }

  @Test
  void duplicateEmailIsReportedAsBadRequest() {
    when(component.create(any(), any()))
        .thenThrow(new DataIntegrityException("error.adms.email.duplicate", "ada@example.com"));

    graphQlTester.document("mutation { createUser(input: { name: \"Ada\", surname: \"Lovelace\","
            + " email: \"ada@example.com\", phoneNumber: \"+390000000000\", role: \"editor\" })"
            + " { uuid } }")
        .execute()
        .errors()
        .expect(error -> error.getErrorType() == ErrorType.BAD_REQUEST
            && "error.adms.email.duplicate".equals(error.getMessage()));
  }

  private User user(String email) {
    return User.builder()
        .uuid(UUID.randomUUID())
        .name("Ada")
        .surname("Lovelace")
        .email(email)
        .phoneNumber("+390000000000")
        .group(Group.builder().uuid(UUID.randomUUID()).role("editor").path("/editor").build())
        .build();
  }

  private UserPage page(User... users) {
    return new UserPage(List.of(users), 0, 20, users.length, 1);
  }
}
