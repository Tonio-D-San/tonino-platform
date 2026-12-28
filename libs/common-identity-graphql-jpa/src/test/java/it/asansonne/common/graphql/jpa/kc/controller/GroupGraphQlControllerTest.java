package it.asansonne.common.graphql.jpa.kc.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.asansonne.common.core.exception.custom.ConflictException;
import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.graphql.conf.GraphQlConf;
import it.asansonne.common.graphql.jpa.kc.csr.component.GroupComponent;
import it.asansonne.common.graphql.jpa.kc.dto.page.GroupPage;
import it.asansonne.common.graphql.jpa.kc.exception.handler.GraphQlExceptionResolver;
import it.asansonne.common.identity.dto.request.CreateGroup;
import it.asansonne.common.identity.dto.request.FilterGroup;
import it.asansonne.common.identity.dto.request.UpdateGroup;
import it.asansonne.common.identity.dto.response.Group;
import java.util.List;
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
    controllers = GroupGraphQlController.class,
    properties = {
        "spring.graphql.schema.locations=classpath*:graphql/**/",
        "spring.graphql.schema.file-extensions=.graphql"
    }
)
@Import({GraphQlConf.class, GraphQlExceptionResolver.class})
class GroupGraphQlControllerTest {

  private static final String GROUP_FIELDS = "uuid role path description";

  @Autowired
  private GraphQlTester graphQlTester;

  @MockitoBean
  private GroupComponent component;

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
  void findsGroupByUuid() {
    var group = group("admin");
    when(component.findByUuid(any(), eq(group.uuid()))).thenReturn(group);

    graphQlTester.document("query($uuid: ID!) { groupByUuid(uuid: $uuid) { " + GROUP_FIELDS + " } }")
        .variable("uuid", group.uuid())
        .execute()
        .path("groupByUuid.role").entity(String.class).isEqualTo("admin")
        .path("groupByUuid.path").entity(String.class).isEqualTo("/admin")
        .path("groupByUuid.description").entity(String.class).isEqualTo("Gruppo admin");
  }

  @Test
  void findsGroupByRole() {
    when(component.findByRole("admin")).thenReturn(group("admin"));

    graphQlTester.document("{ groupByRole(role: \"admin\") { " + GROUP_FIELDS + " } }")
        .execute()
        .path("groupByRole.role").entity(String.class).isEqualTo("admin");
  }

  @Test
  void searchesGroupsWithFilterAndDefaultPaging() {
    when(component.findAll(any(), any(), any())).thenReturn(page(group("admin")));

    graphQlTester.document("{ groups(filter: { role: \"adm\" }) { content { role } page size"
            + " totalElements totalPages } }")
        .execute()
        .path("groups.content[0].role").entity(String.class).isEqualTo("admin")
        .path("groups.totalElements").entity(Integer.class).isEqualTo(1);

    var filter = ArgumentCaptor.forClass(FilterGroup.class);
    var pageable = ArgumentCaptor.forClass(Pageable.class);
    verify(component).findAll(any(), filter.capture(), pageable.capture());
    assertThat(filter.getValue().role()).isEqualTo("adm");
    assertThat(pageable.getValue().getPageNumber()).isZero();
    assertThat(pageable.getValue().getPageSize()).isEqualTo(20);
    assertThat(pageable.getValue().getSort().getOrderFor("updatedAt").getDirection())
        .isEqualTo(Sort.Direction.ASC);
  }

  @Test
  void findsGroupsByActiveFlagWithTheRequestedPaging() {
    when(component.findByIsActive(any(), eq(true), any())).thenReturn(page(group("admin")));

    graphQlTester.document("{ groupsByIsActive(isActive: true, page: 1, size: 5, direction: \"DESC\")"
            + " { content { role } } }")
        .execute()
        .path("groupsByIsActive.content[0].role").entity(String.class).isEqualTo("admin");

    var pageable = ArgumentCaptor.forClass(Pageable.class);
    verify(component).findByIsActive(any(), eq(true), pageable.capture());
    assertThat(pageable.getValue().getPageNumber()).isEqualTo(1);
    assertThat(pageable.getValue().getPageSize()).isEqualTo(5);
    assertThat(pageable.getValue().getSort().getOrderFor("updatedAt").getDirection())
        .isEqualTo(Sort.Direction.DESC);
  }

  @Test
  void createsGroup() {
    when(component.create(any(), any())).thenReturn(group("editor"));

    graphQlTester.document("mutation { createGroup(input: { role: \"editor\","
            + " description: \"Redattori\" }) { " + GROUP_FIELDS + " } }")
        .execute()
        .path("createGroup.role").entity(String.class).isEqualTo("editor");

    var input = ArgumentCaptor.forClass(CreateGroup.class);
    verify(component).create(any(), input.capture());
    assertThat(input.getValue().role()).isEqualTo("editor");
    assertThat(input.getValue().description()).isEqualTo("Redattori");
  }

  @Test
  void updatesGroup() {
    var group = group("admin");
    when(component.updateByUuid(any(), eq(group.uuid()), any())).thenReturn(group);

    graphQlTester.document("mutation($uuid: ID!) { updateGroup(uuid: $uuid,"
            + " input: { description: \"Nuova\" }) { " + GROUP_FIELDS + " } }")
        .variable("uuid", group.uuid())
        .execute()
        .path("updateGroup.role").entity(String.class).isEqualTo("admin");

    var input = ArgumentCaptor.forClass(UpdateGroup.class);
    verify(component).updateByUuid(any(), eq(group.uuid()), input.capture());
    assertThat(input.getValue().description()).isEqualTo("Nuova");
  }

  @Test
  void deletesGroupWhenConfirmed() {
    var uuid = UUID.randomUUID();
    when(component.deleteByUuid(any(), eq(uuid))).thenReturn(true);

    graphQlTester.document("mutation($uuid: ID!) { deleteGroup(uuid: $uuid, delete: true) }")
        .variable("uuid", uuid)
        .execute()
        .path("deleteGroup").entity(Boolean.class).isEqualTo(true);
  }

  @Test
  void doesNotDeleteGroupWithoutConfirmation() {
    var uuid = UUID.randomUUID();

    graphQlTester.document("mutation($uuid: ID!) { deleteGroup(uuid: $uuid, delete: false) }")
        .variable("uuid", uuid)
        .execute()
        .path("deleteGroup").entity(Boolean.class).isEqualTo(false);
    verify(component, never()).deleteByUuid(any(), any());
  }

  @Test
  void missingGroupIsReportedAsNotFound() {
    var uuid = UUID.randomUUID();
    when(component.findByUuid(any(), eq(uuid)))
        .thenThrow(new NotFoundException("error.adms.group.not.found"));

    graphQlTester.document("query($uuid: ID!) { groupByUuid(uuid: $uuid) { uuid } }")
        .variable("uuid", uuid)
        .execute()
        .errors()
        .expect(error -> error.getErrorType() == ErrorType.NOT_FOUND
            && "error.adms.group.not.found".equals(error.getMessage()))
        .verify();
  }

  @Test
  void deletingAGroupWithUsersIsReportedAsBadRequest() {
    var uuid = UUID.randomUUID();
    when(component.deleteByUuid(any(), eq(uuid)))
        .thenThrow(new ConflictException("error.adms.group.not.empty", "admin"));

    graphQlTester.document("mutation($uuid: ID!) { deleteGroup(uuid: $uuid, delete: true) }")
        .variable("uuid", uuid)
        .execute()
        .errors()
        .expect(error -> error.getErrorType() == ErrorType.BAD_REQUEST
            && "error.adms.group.not.empty".equals(error.getMessage()))
        .verify();
  }

  private Group group(String role) {
    return Group.builder()
        .uuid(UUID.randomUUID())
        .role(role)
        .path("/" + role)
        .description("Gruppo " + role)
        .users(List.of())
        .build();
  }

  private GroupPage page(Group... groups) {
    return new GroupPage(List.of(groups), 0, 20, groups.length, 1);
  }
}
