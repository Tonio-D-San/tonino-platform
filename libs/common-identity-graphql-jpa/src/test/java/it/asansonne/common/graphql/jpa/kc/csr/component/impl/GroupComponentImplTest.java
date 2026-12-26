package it.asansonne.common.graphql.jpa.kc.csr.component.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.asansonne.common.graphql.jpa.kc.csr.service.GroupService;
import it.asansonne.common.graphql.jpa.kc.mapper.GroupMapper;
import it.asansonne.common.graphql.jpa.kc.model.GroupModel;
import it.asansonne.common.identity.dto.request.CreateGroup;
import it.asansonne.common.identity.dto.request.UpdateGroup;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class GroupComponentImplTest {
  private final GroupService service = mock(GroupService.class);
  private final GroupComponentImpl component = new GroupComponentImpl(new GroupMapper(), service);

  @Test
  void findsGroupByRoleAndMapsItToDto() {
    var model = groupModel("admin", "Amministratori");
    when(service.findByRole("admin")).thenReturn(model);

    var group = component.findByRole("admin");

    assertThat(group.role()).isEqualTo("admin");
    assertThat(group.description()).isEqualTo("Amministratori");
  }

  @Test
  void createsGroupFromInputWithEmptyPath() {
    var input = CreateGroup.builder().role("editor").description("Redattori").build();
    when(service.create(any(), any())).thenAnswer(invocation -> {
      GroupModel saved = invocation.getArgument(1);
      return groupModel(saved.getRole(), saved.getDescription());
    });

    var group = component.create(null, input);

    var captor = ArgumentCaptor.forClass(GroupModel.class);
    verify(service).create(eq(null), captor.capture());
    assertThat(captor.getValue().getRole()).isEqualTo("editor");
    assertThat(captor.getValue().getPath()).isEmpty();
    assertThat(group.role()).isEqualTo("editor");
  }

  @Test
  void createsGroupWhenSavedEntityHasNoUsersList() {
    var input = CreateGroup.builder().role("editor").description("Redattori").build();
    when(service.create(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

    assertThat(component.create(null, input).role()).isEqualTo("editor");
  }

  @Test
  void findsGroupByUuid() {
    var uuid = UUID.randomUUID();
    var model = groupModel("viewer", "Lettori");
    when(service.findByUuid(null, uuid)).thenReturn(model);

    assertThat(component.findByUuid(null, uuid).role()).isEqualTo("viewer");
  }

  @Test
  void findsGroupsByActiveFlagAndMapsPage() {
    var pageable = PageRequest.of(0, 10);
    var page = new PageImpl<>(List.of(groupModel("admin", "Amministratori")), pageable, 1);
    when(service.findByIsActive(null, true, pageable)).thenReturn(page);

    var result = component.findByIsActive(null, true, pageable);

    assertThat(result.content()).extracting("role").containsExactly("admin");
    assertThat(result.totalElements()).isEqualTo(1);
  }

  @Test
  void deletesGroupThroughService() {
    var uuid = UUID.randomUUID();
    var model = groupModel("admin", "Amministratori");
    when(service.findByUuid(null, uuid)).thenReturn(model);
    when(service.deleteByUuid(null, model)).thenReturn(true);

    assertThat(component.deleteByUuid(null, uuid)).isTrue();
    verify(service).deleteByUuid(null, model);
  }

  @Test
  void updatesGroupDescriptionByUuid() {
    var uuid = UUID.randomUUID();
    var input = UpdateGroup.builder().description("Nuova descrizione").build();
    when(service.findByUuid(null, uuid)).thenReturn(groupModel("admin", "Vecchia"));
    when(service.update(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

    var group = component.updateByUuid(null, uuid, input);

    assertThat(group.role()).isEqualTo("admin");
    assertThat(group.description()).isEqualTo("Nuova descrizione");
  }

  @Test
  void updateWithoutDescriptionKeepsCurrentDescription() {
    var uuid = UUID.randomUUID();
    when(service.findByUuid(null, uuid)).thenReturn(groupModel("admin", "Vecchia"));
    when(service.update(any(), any())).thenAnswer(invocation -> invocation.getArgument(1));

    var group = component.updateByUuid(null, uuid, UpdateGroup.builder().build());

    assertThat(group.description()).isEqualTo("Vecchia");
  }

  private GroupModel groupModel(String role, String description) {
    return GroupModel.builder()
        .role(role)
        .path("/" + role)
        .description(description)
        .users(List.of())
        .build();
  }
}
