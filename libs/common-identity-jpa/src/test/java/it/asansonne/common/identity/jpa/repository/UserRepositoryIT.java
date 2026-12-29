package it.asansonne.common.identity.jpa.repository;

import static it.asansonne.common.identity.jpa.support.IdentityFixtures.group;
import static it.asansonne.common.identity.jpa.support.IdentityFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import it.asansonne.common.identity.jpa.model.GroupModel;
import it.asansonne.common.identity.jpa.model.UserModel;
import it.asansonne.common.identity.jpa.support.IdentityJpaIT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

@IdentityJpaIT
class UserRepositoryIT {

  @Autowired
  private GroupRepository groupRepository;

  @Autowired
  private UserRepository userRepository;

  @Test
  void userIsSavedWithItsGroup() {
    GroupModel admins = groupRepository.saveAndFlush(group("admins"));
    UserModel saved = userRepository.saveAndFlush(user("mario.rossi@example.com", admins));

    assertThat(userRepository.findByEmail("mario.rossi@example.com"))
        .hasValueSatisfying(found -> {
          assertThat(found.getUuid()).isEqualTo(saved.getUuid());
          assertThat(found.getGroup().getRole()).isEqualTo("admins");
        });
  }

  @Test
  void emailIsUnique() {
    GroupModel admins = groupRepository.saveAndFlush(group("admins"));
    userRepository.saveAndFlush(user("mario.rossi@example.com", admins));

    assertThatThrownBy(() -> userRepository.saveAndFlush(user("mario.rossi@example.com", admins)))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("uk_users_email");
  }

  @Test
  void groupMustExist() {
    GroupModel notSaved = group("ghosts");

    assertThatThrownBy(() -> userRepository.saveAndFlush(user("mario.rossi@example.com", notSaved)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }
}
