package it.asansonne.common.identity.jpa.repository;

import static it.asansonne.common.identity.jpa.support.IdentityFixtures.group;
import static it.asansonne.common.identity.jpa.support.IdentityFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import it.asansonne.common.identity.jpa.model.GroupModel;
import it.asansonne.common.identity.jpa.support.IdentityJpaIT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

@IdentityJpaIT
class GroupRepositoryIT {

  @Autowired
  private GroupRepository groupRepository;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private TestEntityManager entityManager;

  @Test
  void groupWithoutUsersIsEmpty() {
    GroupModel admins = groupRepository.saveAndFlush(group("admins"));

    assertThat(groupRepository.existsByUuidAndUsersIsNotEmpty(admins.getUuid())).isFalse();
  }

  @Test
  void groupWithUsersIsNotEmpty() {
    GroupModel admins = groupRepository.saveAndFlush(group("admins"));
    userRepository.saveAndFlush(user("mario.rossi@example.com", admins));

    assertThat(groupRepository.existsByUuidAndUsersIsNotEmpty(admins.getUuid())).isTrue();
  }

  @Test
  void roleIsUnique() {
    groupRepository.saveAndFlush(group("admins"));

    assertThatThrownBy(() -> groupRepository.saveAndFlush(group("admins")))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("uk_groups_role");
  }

  @Test
  void groupWithUsersCannotBeDeleted() {
    GroupModel admins = groupRepository.saveAndFlush(group("admins"));
    userRepository.saveAndFlush(user("mario.rossi@example.com", admins));
    // Senza gli oggetti in memoria è PostgreSQL, non Hibernate, a rifiutare la cancellazione.
    entityManager.clear();

    assertThatThrownBy(() -> {
      groupRepository.deleteById(admins.getUuid());
      groupRepository.flush();
    }).isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("fk_users_group");
  }
}
