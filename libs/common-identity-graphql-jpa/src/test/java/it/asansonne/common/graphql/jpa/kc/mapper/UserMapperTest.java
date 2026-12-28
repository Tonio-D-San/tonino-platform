package it.asansonne.common.graphql.jpa.kc.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import it.asansonne.common.core.enums.ErrorMessage;
import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.graphql.jpa.kc.model.GroupModel;
import it.asansonne.common.graphql.jpa.kc.model.UserModel;
import it.asansonne.common.identity.dto.request.CreateUser;
import it.asansonne.common.identity.dto.request.UpdateUser;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class UserMapperTest {
  private final UserMapper mapper = new UserMapper();

  @Test
  void createInputCarriesThePersonalDataOnly() {
    var model = mapper.toModel(CreateUser.builder()
        .name("Ada")
        .surname("Lovelace")
        .email("ada@example.com")
        .pswTemp("Temp-Password-1")
        .phoneNumber("+390000000000")
        .role("editor")
        .build());

    assertThat(model.getName()).isEqualTo("Ada");
    assertThat(model.getSurname()).isEqualTo("Lovelace");
    assertThat(model.getEmail()).isEqualTo("ada@example.com");
    assertThat(model.getPhoneNumber()).isEqualTo("+390000000000");
    assertThat(model.getGroup()).isNull();
  }

  @Test
  void updateInputCarriesOnlyEmailAndPhoneNumber() {
    var model = mapper.toModel(UpdateUser.builder()
        .email("ada@example.com")
        .phoneNumber("+390000000000")
        .build());

    assertThat(model.getEmail()).isEqualTo("ada@example.com");
    assertThat(model.getPhoneNumber()).isEqualTo("+390000000000");
    assertThat(model.getName()).isNull();
    assertThat(model.getSurname()).isNull();
  }

  @Test
  void rejectsMissingInputs() {
    assertThatThrownBy(() -> mapper.toModel((CreateUser) null))
        .isInstanceOf(NotFoundException.class)
        .hasMessage(ErrorMessage.DTO_NOT_FOUND.getCode());
    assertThatThrownBy(() -> mapper.toModel((UpdateUser) null))
        .isInstanceOf(NotFoundException.class)
        .hasMessage(ErrorMessage.DTO_NOT_FOUND.getCode());
  }

  @Test
  void mapsEveryFieldOfTheUserToTheDto() {
    var model = userModel("ada@example.com");

    var dto = mapper.toDto(model);

    assertThat(dto.uuid()).isEqualTo(model.getUuid());
    assertThat(dto.createdAt()).isEqualTo(model.getCreatedAt());
    assertThat(dto.updatedAt()).isEqualTo(model.getUpdatedAt());
    assertThat(dto.isActive()).isTrue();
    assertThat(dto.name()).isEqualTo("Ada");
    assertThat(dto.surname()).isEqualTo("Lovelace");
    assertThat(dto.email()).isEqualTo("ada@example.com");
    assertThat(dto.phoneNumber()).isEqualTo("+390000000000");
  }

  @Test
  void mapsTheGroupAsALittleDtoWithoutItsUsers() {
    var group = mapper.toDto(userModel("ada@example.com")).group();

    assertThat(group.role()).isEqualTo("editor");
    assertThat(group.path()).isEqualTo("/editor");
    assertThat(group.users()).isNull();
  }

  @Test
  void littleDtoHasTheUserFieldsButNoGroup() {
    var model = userModel("ada@example.com");

    var dto = mapper.toLittleDto(model);

    assertThat(dto.uuid()).isEqualTo(model.getUuid());
    assertThat(dto.email()).isEqualTo("ada@example.com");
    assertThat(dto.group()).isNull();
  }

  @Test
  void mapsAPageKeepingItsPaginationData() {
    var models = List.of(userModel("ada@example.com"), userModel("alan@example.com"));
    var page = new PageImpl<>(models, PageRequest.of(1, 2), 5);

    var result = mapper.toPage(page);

    assertThat(result.content()).extracting("email")
        .containsExactly("ada@example.com", "alan@example.com");
    assertThat(result.page()).isEqualTo(1);
    assertThat(result.size()).isEqualTo(2);
    assertThat(result.totalElements()).isEqualTo(5);
    assertThat(result.totalPages()).isEqualTo(3);
  }

  @Test
  void rejectsMissingModels() {
    assertThatThrownBy(() -> mapper.toDto((UserModel) null))
        .isInstanceOf(NotFoundException.class)
        .hasMessage(ErrorMessage.MODEL_NOT_FOUND.getCode());
    assertThatThrownBy(() -> mapper.toLittleDto((UserModel) null))
        .isInstanceOf(NotFoundException.class)
        .hasMessage(ErrorMessage.MODEL_NOT_FOUND.getCode());
    assertThatThrownBy(() -> mapper.toPage((Page<UserModel>) null))
        .isInstanceOf(NotFoundException.class)
        .hasMessage(ErrorMessage.MODEL_NOT_FOUND.getCode());
  }

  private UserModel userModel(String email) {
    return UserModel.builder()
        .uuid(UUID.randomUUID())
        .name("Ada")
        .surname("Lovelace")
        .email(email)
        .phoneNumber("+390000000000")
        .group(GroupModel.builder().uuid(UUID.randomUUID()).role("editor").path("/editor").build())
        .build();
  }
}
