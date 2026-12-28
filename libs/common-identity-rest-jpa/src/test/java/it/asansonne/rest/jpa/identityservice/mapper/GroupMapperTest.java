package it.asansonne.rest.jpa.identityservice.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import it.asansonne.common.core.enums.ErrorMessage;
import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.identity.dto.request.UpdateGroup;
import it.asansonne.rest.jpa.identityservice.model.GroupModel;
import it.asansonne.rest.jpa.identityservice.model.UserModel;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class GroupMapperTest {
  private final GroupMapper mapper = new GroupMapper();

  @Test
  void mapsEveryFieldOfTheGroupToTheDto() {
    var model = groupModel("admin", List.of(userModel("ada@example.com")));

    var dto = mapper.toDto(model);

    assertThat(dto.uuid()).isEqualTo(model.getUuid());
    assertThat(dto.createdAt()).isEqualTo(model.getCreatedAt());
    assertThat(dto.updatedAt()).isEqualTo(model.getUpdatedAt());
    assertThat(dto.role()).isEqualTo("admin");
    assertThat(dto.path()).isEqualTo("/admin");
    assertThat(dto.description()).isEqualTo("Gruppo admin");
  }

  @Test
  void mapsUsersAsLittleDtosWithoutTheirGroup() {
    var model = groupModel("admin", List.of(userModel("ada@example.com")));

    var users = mapper.toDto(model).users();

    assertThat(users).singleElement().satisfies(user -> {
      assertThat(user.email()).isEqualTo("ada@example.com");
      assertThat(user.group()).isNull();
    });
  }

  @Test
  void mapsMissingUsersToAnEmptyList() {
    assertThat(mapper.toDto(groupModel("admin", null)).users()).isEmpty();
  }

  @Test
  void littleDtoHasTheGroupFieldsButNoUsers() {
    var model = groupModel("admin", List.of(userModel("ada@example.com")));

    var dto = mapper.toLittleDto(model);

    assertThat(dto.uuid()).isEqualTo(model.getUuid());
    assertThat(dto.role()).isEqualTo("admin");
    assertThat(dto.path()).isEqualTo("/admin");
    assertThat(dto.description()).isEqualTo("Gruppo admin");
    assertThat(dto.users()).isNull();
  }

  @Test
  void mapsAPageKeepingItsPaginationData() {
    var models = List.of(groupModel("admin", null), groupModel("viewer", null));
    var page = new PageImpl<>(models, PageRequest.of(1, 2), 5);

    var result = mapper.toDto(page);

    assertThat(result.getContent()).extracting("role").containsExactly("admin", "viewer");
    assertThat(result.getNumber()).isEqualTo(1);
    assertThat(result.getSize()).isEqualTo(2);
    assertThat(result.getTotalElements()).isEqualTo(5);
  }

  @Test
  void rejectsMissingModels() {
    assertThatThrownBy(() -> mapper.toDto((GroupModel) null))
        .isInstanceOf(NotFoundException.class)
        .hasMessage(ErrorMessage.MODEL_NOT_FOUND.getCode());
    assertThatThrownBy(() -> mapper.toLittleDto(null))
        .isInstanceOf(NotFoundException.class)
        .hasMessage(ErrorMessage.MODEL_NOT_FOUND.getCode());
  }

  @Test
  void updateInputCarriesOnlyTheDescription() {
    var model = mapper.updateToModel(UpdateGroup.builder().description("Nuova").build());

    assertThat(model.getDescription()).isEqualTo("Nuova");
    assertThat(model.getRole()).isNull();
    assertThat(model.getPath()).isNull();
  }

  private GroupModel groupModel(String role, List<UserModel> users) {
    return GroupModel.builder()
        .uuid(UUID.randomUUID())
        .role(role)
        .path("/" + role)
        .description("Gruppo " + role)
        .users(users)
        .build();
  }

  private UserModel userModel(String email) {
    return UserModel.builder()
        .uuid(UUID.randomUUID())
        .name("Ada")
        .surname("Lovelace")
        .email(email)
        .phoneNumber("+390000000000")
        .build();
  }
}
