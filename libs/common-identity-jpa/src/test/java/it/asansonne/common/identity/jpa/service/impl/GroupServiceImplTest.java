package it.asansonne.common.identity.jpa.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.identity.dto.request.FilterGroup;
import it.asansonne.common.identity.jpa.model.GroupModel;
import it.asansonne.common.identity.jpa.repository.GroupRepository;
import it.asansonne.common.identity.jpa.repository.specification.GroupSpecifications;
import it.asansonne.common.identity.jpa.service.GroupService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

class GroupServiceImplTest {
  private static final String GROUP_NOT_FOUND = "error.identity.group.not.found";

  private final GroupRepository repository = mock(GroupRepository.class);
  private final GroupSpecifications specifications = mock(GroupSpecifications.class);
  private final GroupServiceImpl service = new GroupServiceImpl(repository, specifications);

  @Test
  void serviceCanBeCreatedBySpringWithTheScannedSpecifications() {
    try (var context = new AnnotationConfigApplicationContext()) {
      context.registerBean(GroupRepository.class, () -> mock(GroupRepository.class));
      context.scan(GroupSpecifications.class.getPackageName());
      context.registerBean(GroupServiceImpl.class);
      context.refresh();

      assertThat(context.getBean(GroupService.class)).isNotNull();
    }
  }

  @Test
  void findsExistingGroupUsingTheRequestedRole() {
    var group = GroupModel.builder().role("admin").build();
    when(repository.findByRole("admin")).thenReturn(Optional.of(group));

    assertThat(service.findByRole(null, "admin")).isSameAs(group);
  }

  @Test
  void rejectsRolesThatDoNotExist() {
    when(repository.findByRole("missing")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.findByRole(null, "missing"))
        .isInstanceOfSatisfying(NotFoundException.class, error -> {
          assertThat(error.getErrorCode()).isEqualTo(GROUP_NOT_FOUND);
          assertThat(error.getArgs()).containsExactly("missing");
        });
  }

  @Test
  void findsExistingGroupUsingTheRequestedPathAndDescription() {
    var group = GroupModel.builder().role("admin").path("/admin").description("Admins").build();
    when(repository.findByPath("/admin")).thenReturn(Optional.of(group));
    when(repository.findByDescription("Admins")).thenReturn(Optional.of(group));

    assertThat(service.findByPath(null, "/admin")).isSameAs(group);
    assertThat(service.findByDescription(null, "Admins")).isSameAs(group);
  }

  @Test
  void findsGroupByUuid() {
    var uuid = UUID.randomUUID();
    var group = GroupModel.builder().uuid(uuid).role("admin").build();
    when(repository.findByUuid(uuid)).thenReturn(Optional.of(group));

    assertThat(service.findByUuid(null, uuid)).isSameAs(group);
  }

  @Test
  void rejectsUuidsThatDoNotExist() {
    var uuid = UUID.randomUUID();
    when(repository.findByUuid(uuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.findByUuid(null, uuid))
        .isInstanceOf(NotFoundException.class)
        .hasMessage(GROUP_NOT_FOUND);
  }

  @Test
  void searchesWithTheSpecificationBuiltFromTheFilter() {
    var filter = FilterGroup.builder().role("adm").build();
    var pageable = PageRequest.of(0, 10);
    Specification<GroupModel> specification = (root, query, cb) -> null;
    var page = new PageImpl<>(List.of(GroupModel.builder().role("admin").build()), pageable, 1);
    when(specifications.withFilter(filter)).thenReturn(specification);
    when(repository.findAll(specification, pageable)).thenReturn(page);

    assertThat(service.findAll(null, filter, pageable)).isSameAs(page);
  }

  @Test
  void findsGroupsByActiveFlag() {
    var pageable = PageRequest.of(0, 10);
    var page = new PageImpl<>(List.of(GroupModel.builder().role("admin").build()), pageable, 1);
    when(repository.findByIsActive(true, pageable)).thenReturn(page);

    assertThat(service.findByIsActive(null, true, pageable)).isSameAs(page);
  }

  @Test
  void createsThroughTheRepository() {
    var group = GroupModel.builder().role("admin").build();
    when(repository.saveAndFlush(group)).thenReturn(group);

    assertThat(service.create(null, group)).isSameAs(group);
    verify(repository, never()).save(group);
  }

  @Test
  void updatesExistingGroup() {
    var uuid = UUID.randomUUID();
    var group = GroupModel.builder().uuid(uuid).role("admin").build();
    when(repository.existsByUuid(uuid)).thenReturn(true);
    when(repository.saveAndFlush(group)).thenReturn(group);

    assertThat(service.update(null, group)).isSameAs(group);
  }

  @Test
  void updateOfMissingGroupReportsGroupNotFound() {
    var uuid = UUID.randomUUID();
    var group = GroupModel.builder().uuid(uuid).role("admin").build();
    when(repository.existsByUuid(uuid)).thenReturn(false);

    assertThatThrownBy(() -> service.update(null, group))
        .isInstanceOf(NotFoundException.class)
        .hasMessage(GROUP_NOT_FOUND);
  }

  @Test
  void deletesExistingGroupAndFlushesSoConstraintErrorsSurfaceBeforeKeycloak() {
    var uuid = UUID.randomUUID();
    var group = GroupModel.builder().uuid(uuid).role("admin").build();
    when(repository.existsByUuid(uuid)).thenReturn(true);

    assertThat(service.deleteByUuid(null, group)).isTrue();
    verify(repository).delete(group);
    verify(repository).flush();
  }

  @Test
  void deleteOfMissingGroupReportsGroupNotFound() {
    var uuid = UUID.randomUUID();
    var group = GroupModel.builder().uuid(uuid).role("admin").build();
    when(repository.existsByUuid(uuid)).thenReturn(false);

    assertThatThrownBy(() -> service.deleteByUuid(null, group))
        .isInstanceOf(NotFoundException.class)
        .hasMessage(GROUP_NOT_FOUND);
    verify(repository, never()).delete(group);
  }

  @Test
  void tellsWhetherTheGroupHasUsers() {
    var uuid = UUID.randomUUID();
    var group = GroupModel.builder().uuid(uuid).role("admin").build();
    when(repository.existsByUuidAndUsersIsNotEmpty(uuid)).thenReturn(true);

    assertThat(service.hasUsers(group)).isTrue();
  }

  @Test
  void tellsWhenTheGroupIsEmpty() {
    var uuid = UUID.randomUUID();
    var group = GroupModel.builder().uuid(uuid).role("admin").build();
    when(repository.existsByUuidAndUsersIsNotEmpty(uuid)).thenReturn(false);

    assertThat(service.hasUsers(group)).isFalse();
  }
}
