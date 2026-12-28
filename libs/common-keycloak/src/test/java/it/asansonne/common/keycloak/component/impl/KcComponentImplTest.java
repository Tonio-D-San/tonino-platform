package it.asansonne.common.keycloak.component.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import it.asansonne.common.keycloak.dto.input.UpdateKcGroup;
import it.asansonne.common.keycloak.dto.output.KcGroup;
import it.asansonne.common.keycloak.service.KcService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class KcComponentImplTest {
  private final KcService service = mock(KcService.class);
  private final KcComponentImpl component = new KcComponentImpl(service);

  @Test
  void updatesGroupThroughTheService() {
    var uuid = UUID.randomUUID();
    var request = UpdateKcGroup.builder().name("admin").build();
    var group = new KcGroup(uuid, "admin", "/admin", Map.of(), List.of());
    when(service.updateKcGroup(uuid, request)).thenReturn(group);

    assertThat(component.updateKcGroup(uuid, request)).isSameAs(group);
  }
}
