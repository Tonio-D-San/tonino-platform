package it.asansonne.common.identity.jpa.repository.specification;

import static it.asansonne.common.identity.jpa.support.IdentityFixtures.group;
import static it.asansonne.common.identity.jpa.support.IdentityFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;

import it.asansonne.common.identity.dto.request.FilterGroup;
import it.asansonne.common.identity.dto.request.FilterUser;
import it.asansonne.common.identity.jpa.model.GroupModel;
import it.asansonne.common.identity.jpa.model.UserModel;
import it.asansonne.common.identity.jpa.repository.GroupRepository;
import it.asansonne.common.identity.jpa.repository.UserRepository;
import it.asansonne.common.identity.jpa.support.IdentityJpaIT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * I filtri di {@link GroupSpecifications} e {@link UserSpecifications} tradotti in SQL da
 * Hibernate ed eseguiti su PostgreSQL.
 */
@IdentityJpaIT
class SpecificationsIT {

  private final GroupSpecifications groupSpecifications = new GroupSpecifications();
  private final UserSpecifications userSpecifications = new UserSpecifications();

  @Autowired
  private GroupRepository groupRepository;

  @Autowired
  private UserRepository userRepository;

  private GroupModel admins;
  private GroupModel editors;

  @BeforeEach
  void setUp() {
    admins = groupRepository.saveAndFlush(group("admins"));
    editors = group("editors");
    editors.deactivate();
    editors = groupRepository.saveAndFlush(editors);
    userRepository.saveAndFlush(user("mario.rossi@example.com", admins));
    UserModel anna = user("Anna.Bianchi@example.com", editors);
    anna.setName("Anna");
    anna.setSurname("Bianchi");
    userRepository.saveAndFlush(anna);
  }

  @Test
  void groupsByRolePathAndDescriptionIgnoringCase() {
    assertThat(groups(FilterGroup.builder().role("ADM").build())).containsExactly("admins");
    assertThat(groups(FilterGroup.builder().path("/edit").build())).containsExactly("editors");
    assertThat(groups(FilterGroup.builder().description("gruppo").build()))
        .containsExactlyInAnyOrder("admins", "editors");
  }

  @Test
  void groupsByPartialUuidAndActiveFlag() {
    String uuidPart = admins.getUuid().toString().substring(0, 8).toUpperCase();

    assertThat(groups(FilterGroup.builder().uuid(uuidPart).build())).containsExactly("admins");
    assertThat(groups(FilterGroup.builder().isActive(false).build())).containsExactly("editors");
  }

  @Test
  void usersByNameSurnameAndExactEmailIgnoringCase() {
    assertThat(users(FilterUser.builder().name("ann").build()))
        .containsExactly("Anna.Bianchi@example.com");
    assertThat(users(FilterUser.builder().surname("ROSS").build()))
        .containsExactly("mario.rossi@example.com");
    assertThat(users(FilterUser.builder().email("anna.bianchi@example.com").build()))
        .containsExactly("Anna.Bianchi@example.com");
  }

  @Test
  void usersByGroupRoleAndActiveFlag() {
    assertThat(users(FilterUser.builder().role("editors").build()))
        .containsExactly("Anna.Bianchi@example.com");
    assertThat(users(FilterUser.builder().isActive(true).role("admins").build()))
        .containsExactly("mario.rossi@example.com");
  }

  private java.util.List<String> groups(FilterGroup filter) {
    return groupRepository.findAll(groupSpecifications.withFilter(filter)).stream()
        .map(GroupModel::getRole).toList();
  }

  private java.util.List<String> users(FilterUser filter) {
    return userRepository.findAll(userSpecifications.withFilter(filter)).stream()
        .map(UserModel::getEmail).toList();
  }
}
