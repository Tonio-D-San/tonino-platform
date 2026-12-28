package it.asansonne.common.graphql.jpa.kc.csr.component.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import it.asansonne.common.graphql.jpa.kc.mapper.UserMapper;
import it.asansonne.common.identity.dto.request.CreateUser;
import it.asansonne.common.identity.dto.request.FilterUser;
import it.asansonne.common.identity.dto.request.UpdateUser;
import it.asansonne.common.identity.jpa.component.UserManager;
import it.asansonne.common.identity.jpa.model.GroupModel;
import it.asansonne.common.identity.jpa.model.UserModel;
import it.asansonne.common.identity.jpa.service.UserService;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

class UserComponentImplTest {
  private final UserService service = mock(UserService.class);
  private final UserManager manager = mock(UserManager.class);
  private final UserComponentImpl component =
      new UserComponentImpl(service, new UserMapper(), manager);

  @Nested
  class Read {

    @Test
    void findsUserByEmail() {
      when(service.findByEmail(null, "ada@example.com")).thenReturn(user("ada@example.com"));

      assertThat(component.userByEmail(null, "ada@example.com").email())
          .isEqualTo("ada@example.com");
    }

    @Test
    void findsUserByUuid() {
      var user = user("ada@example.com");
      when(service.findByUuid(null, user.getUuid())).thenReturn(user);

      var dto = component.findByUuid(null, user.getUuid());

      assertThat(dto.uuid()).isEqualTo(user.getUuid());
      assertThat(dto.email()).isEqualTo("ada@example.com");
    }

    @Test
    void findsUsersByActiveFlag() {
      var pageable = PageRequest.of(0, 10);
      var page = new PageImpl<>(List.of(user("ada@example.com")), pageable, 1);
      when(service.findByIsActive(null, true, pageable)).thenReturn(page);

      var result = component.findByIsActive(null, true, pageable);

      assertThat(result.content()).extracting("email").containsExactly("ada@example.com");
      assertThat(result.totalElements()).isEqualTo(1);
    }

    @Test
    void searchesUsersWithTheGivenFilter() {
      var pageable = PageRequest.of(0, 10);
      var filter = FilterUser.builder().name("Ada").build();
      var page = new PageImpl<>(List.of(user("ada@example.com")), pageable, 1);
      when(service.findAll(null, filter, pageable)).thenReturn(page);

      var result = component.findAll(null, filter, pageable);

      assertThat(result.content()).extracting("email").containsExactly("ada@example.com");
    }
  }

  @Nested
  class Write {

    @Test
    void createIsDelegatedToTheManagerAndMapped() {
      var input = CreateUser.builder().name("Ada").surname("Lovelace").email("ada@example.com")
          .pswTemp("Temp-Password-1").phoneNumber("+390000000000").role("editor").build();
      var model = UserModel.builder().uuid(UUID.randomUUID()).name("Ada").surname("Lovelace")
          .email("ada@example.com").phoneNumber("+390000000000")
          .group(GroupModel.builder().role("editor").path("/editor").build()).build();
      when(manager.create(null, input)).thenReturn(model);

      var result = component.create(null, input);

      assertThat(result.uuid()).isEqualTo(model.getUuid());
      assertThat(result.email()).isEqualTo("ada@example.com");
    }

    @Test
    void updateIsDelegatedToTheManagerAndMapped() {
      var input = UpdateUser.builder().phoneNumber("+391111111111").build();
      var model = UserModel.builder().uuid(UUID.randomUUID()).name("Ada").surname("Lovelace")
          .email("ada@example.com").phoneNumber("+390000000000")
          .group(GroupModel.builder().role("editor").path("/editor").build()).build();
      when(manager.updateByUuid(null, model.getUuid(), input)).thenReturn(model);

      var result = component.updateByUuid(null, model.getUuid(), input);

      assertThat(result.uuid()).isEqualTo(model.getUuid());
    }

    @Test
    void updateMapsInsideATransactionSoLazyRelationsCanStillBeLoaded()
        throws NoSuchMethodException {
      var method = UserComponentImpl.class
          .getMethod("updateByUuid", Principal.class, UUID.class, UpdateUser.class);

      assertThat(method.getAnnotation(Transactional.class)).isNotNull();
    }

    @Test
    void deleteIsDelegatedToTheManager() {
      var uuid = UUID.randomUUID();
      when(manager.deleteByUuid(null, uuid)).thenReturn(true);

      assertThat(component.deleteByUuid(null, uuid)).isTrue();
    }
  }

  private UserModel user(String email) {
    return UserModel.builder()
        .uuid(UUID.randomUUID())
        .name("Ada")
        .surname("Lovelace")
        .email(email)
        .phoneNumber("+390000000000")
        .group(group())
        .build();
  }

  private GroupModel group() {
    return GroupModel.builder().role("editor").path("/editor").build();
  }
}
