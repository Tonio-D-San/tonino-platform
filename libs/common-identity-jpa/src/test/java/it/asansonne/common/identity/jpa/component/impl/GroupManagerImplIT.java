package it.asansonne.common.identity.jpa.component.impl;

import static it.asansonne.common.identity.jpa.support.IdentityFixtures.group;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import it.asansonne.common.identity.jpa.model.GroupModel;
import it.asansonne.common.identity.jpa.repository.GroupRepository;
import it.asansonne.common.identity.jpa.repository.specification.GroupSpecifications;
import it.asansonne.common.identity.jpa.service.impl.GroupServiceImpl;
import it.asansonne.common.identity.jpa.support.IdentityJpaIT;
import it.asansonne.common.keycloak.component.KcComponent;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import java.security.Principal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * La transazione di {@link GroupManagerImpl#deleteByUuid} su PostgreSQL reale: se Keycloak
 * fallisce, la cancellazione del gruppo sul DB viene annullata. Il test non apre una propria
 * transazione, così il rollback è quello vero del manager.
 */
@IdentityJpaIT
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({GroupManagerImpl.class, GroupServiceImpl.class, GroupSpecifications.class})
class GroupManagerImplIT {

  private static final Principal PRINCIPAL = () -> "it";

  @Autowired
  private GroupManagerImpl manager;

  @Autowired
  private GroupRepository groupRepository;

  @MockitoBean
  private KcComponent kcComponent;

  @AfterEach
  void cleanUp() {
    groupRepository.deleteAll();
  }

  @Test
  void deleteIsRolledBackWhenKeycloakRefuses() {
    GroupModel admins = groupRepository.saveAndFlush(group("admins"));
    when(kcComponent.deleteKcGroup(admins.getUuid())).thenReturn(false);

    assertThatThrownBy(() -> manager.deleteByUuid(PRINCIPAL, admins.getUuid()))
        .isInstanceOf(KeycloakCallException.class);

    assertThat(groupRepository.existsById(admins.getUuid())).isTrue();
  }

  @Test
  void deleteIsRolledBackWhenKeycloakFails() {
    GroupModel admins = groupRepository.saveAndFlush(group("admins"));
    when(kcComponent.deleteKcGroup(admins.getUuid()))
        .thenThrow(new IllegalStateException("Keycloak non raggiungibile"));

    assertThatThrownBy(() -> manager.deleteByUuid(PRINCIPAL, admins.getUuid()))
        .isInstanceOf(IllegalStateException.class);

    assertThat(groupRepository.existsById(admins.getUuid())).isTrue();
  }

  @Test
  void deleteIsCommittedWhenKeycloakSucceeds() {
    GroupModel admins = groupRepository.saveAndFlush(group("admins"));
    when(kcComponent.deleteKcGroup(admins.getUuid())).thenReturn(true);

    assertThat(manager.deleteByUuid(PRINCIPAL, admins.getUuid())).isTrue();

    assertThat(groupRepository.existsById(admins.getUuid())).isFalse();
  }
}
