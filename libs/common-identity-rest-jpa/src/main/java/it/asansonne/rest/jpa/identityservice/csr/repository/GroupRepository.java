package it.asansonne.rest.jpa.identityservice.csr.repository;

import it.asansonne.common.jpa.repository.FindRepository;
import it.asansonne.rest.jpa.identityservice.model.GroupModel;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * The interface Business user repository.
 */
@Repository
public interface GroupRepository extends FindRepository<GroupModel> {
  /**
   * Find by name optional.
   *
   * @param role the name
   * @return the optional
   */
  Optional<GroupModel> findByRole(String role);

  /**
   * Find by path optional.
   *
   * @param path the path
   * @return the optional
   */
  Optional<GroupModel> findByPath(String path);

  /**
   * Find by description optional.
   *
   * @param description the description
   * @return the optional
   */
  Optional<GroupModel> findByDescription(String description);

  /**
   * Tells whether the group has at least one user.
   *
   * @param uuid the group uuid
   * @return true if the group has users
   */
  boolean existsByUuidAndUsersIsNotEmpty(UUID uuid);
}
