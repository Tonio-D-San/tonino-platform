package it.asansonne.common.jpa.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.junit.jupiter.api.Test;

class BaseModelTest {

  @Test
  void builderGivesANewActiveModelWithTimestamps() {
    long before = System.currentTimeMillis();

    var model = SampleModel.builder().build();

    assertThat(model.getUuid()).isNotNull();
    assertThat(model.getIsActive()).isTrue();
    assertThat(model.getCreatedAt()).isGreaterThanOrEqualTo(before);
    assertThat(model.getUpdatedAt()).isGreaterThanOrEqualTo(before);
  }

  @Test
  void persistFillsOnlyTheMissingValues() {
    var uuid = UUID.randomUUID();
    var model = SampleModel.builder()
        .uuid(uuid).createdAt(1L).updatedAt(null).isActive(null).build();

    model.onCreate();

    assertThat(model.getUuid()).isEqualTo(uuid);
    assertThat(model.getCreatedAt()).isEqualTo(1L);
    assertThat(model.getUpdatedAt()).isNotNull();
    assertThat(model.getIsActive()).isTrue();
  }

  @Test
  void persistGivesAUuidWhenMissing() {
    var model = SampleModel.builder().uuid(null).build();

    model.onCreate();

    assertThat(model.getUuid()).isNotNull();
  }

  @Test
  void updateRefreshesTheUpdateTimestampOnly() {
    var model = SampleModel.builder().createdAt(1L).updatedAt(1L).build();

    model.onUpdate();

    assertThat(model.getCreatedAt()).isEqualTo(1L);
    assertThat(model.getUpdatedAt()).isGreaterThan(1L);
  }

  @Test
  void activationTogglesTheFlag() {
    var model = SampleModel.builder().build();

    model.deactivate();
    assertThat(model.getIsActive()).isFalse();

    model.activate();
    assertThat(model.getIsActive()).isTrue();
  }

  @SuperBuilder
  @NoArgsConstructor
  static class SampleModel extends BaseModel {
  }
}
