package it.asansonne.common.identity.jpa.repository;

import static org.assertj.core.api.Assertions.assertThat;

import it.asansonne.common.identity.jpa.support.IdentityJpaIT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Lo schema distribuito dalla libreria è compatibile con le entity: se Hibernate non lo valida,
 * il contesto non parte.
 */
@IdentityJpaIT
class SchemaIT {

  @Autowired
  private GroupRepository groupRepository;

  @Autowired
  private UserRepository userRepository;

  @Test
  void libraryScriptMatchesTheEntities() {
    assertThat(groupRepository.count()).isZero();
    assertThat(userRepository.count()).isZero();
  }
}
