package it.asansonne.rest.jpa.identityservice.csr.component.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import it.asansonne.common.identity.dto.request.CreateGroup;
import it.asansonne.common.identity.dto.request.FilterGroup;
import it.asansonne.common.identity.dto.request.UpdateGroup;
import it.asansonne.common.identity.jpa.component.GroupManager;
import it.asansonne.common.identity.jpa.model.GroupModel;
import it.asansonne.common.identity.jpa.service.GroupService;
import it.asansonne.rest.jpa.identityservice.mapper.GroupMapper;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

class GroupComponentImplTest {
  private final GroupService service = mock(GroupService.class);
  private final GroupManager manager = mock(GroupManager.class);
  private final GroupComponentImpl component =
      new GroupComponentImpl(service, new GroupMapper(), manager);

  @Nested
  class Read {

    @Test
    void findsGroupByUuid() {
      var uuid = UUID.randomUUID();
      when(service.findByUuid(null, uuid)).thenReturn(groupModel(uuid, "viewer", "Lettori"));

      assertThat(component.findByUuid(null, uuid).role()).isEqualTo("viewer");
    }

    @Test
    void findsGroupsByActiveFlag() {
      var pageable = PageRequest.of(0, 10);
      var page = new PageImpl<>(
          List.of(groupModel(UUID.randomUUID(), "admin", "Amministratori")), pageable, 1);
      when(service.findByIsActive(null, true, pageable)).thenReturn(page);

      var result = component.findByIsActive(null, pageable, true);

      assertThat(result.getContent()).extracting("role").containsExactly("admin");
      assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    void searchesGroupsWithTheGivenFilter() {
      var pageable = PageRequest.of(0, 10);
      var filter = FilterGroup.builder().role("adm").build();
      var page = new PageImpl<>(
          List.of(groupModel(UUID.randomUUID(), "admin", "Amministratori")), pageable, 1);
      when(service.findAll(null, filter, pageable)).thenReturn(page);

      var result = component.findAll(null, filter, pageable);

      assertThat(result.getContent()).extracting("role").containsExactly("admin");
    }
  }

  @Nested
  class Write {

    @Test
    void createIsDelegatedToTheManagerAndMapped() {
      var input = CreateGroup.builder().role("admin").description("Amministratori").build();
      var model = GroupModel.builder().uuid(UUID.randomUUID()).role("admin").path("/admin")
          .description("Amministratori").build();
      when(manager.create(null, input)).thenReturn(model);

      var result = component.create(null, input);

      assertThat(result.uuid()).isEqualTo(model.getUuid());
      assertThat(result.role()).isEqualTo("admin");
    }

    @Test
    void updateIsDelegatedToTheManagerAndMapped() {
      var input = UpdateGroup.builder().description("Amministratori").build();
      var model = GroupModel.builder().uuid(UUID.randomUUID()).role("admin").path("/admin")
          .description("Amministratori").build();
      when(manager.updateByUuid(null, model.getUuid(), input)).thenReturn(model);

      var result = component.updateByUuid(null, model.getUuid(), input);

      assertThat(result.uuid()).isEqualTo(model.getUuid());
    }

    @Test
    void updateMapsInsideATransactionSoLazyRelationsCanStillBeLoaded()
        throws NoSuchMethodException {
      var method = GroupComponentImpl.class
          .getMethod("updateByUuid", Principal.class, UUID.class, UpdateGroup.class);

      assertThat(method.getAnnotation(Transactional.class)).isNotNull();
    }

    @Test
    void deleteIsDelegatedToTheManager() {
      var uuid = UUID.randomUUID();
      when(manager.deleteByUuid(null, uuid)).thenReturn(true);

      assertThat(component.deleteByUuid(null, uuid)).isTrue();
    }
  }

  private GroupModel groupModel(UUID uuid, String role, String description) {
    return GroupModel.builder()
        .uuid(uuid)
        .role(role)
        .path("/" + role)
        .description(description)
        .build();
  }
}
