package org.terrevivante.tvjournalists.infrastructure.persistence.springdata;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.terrevivante.tvjournalists.infrastructure.persistence.entity.ApplicationUserEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Users are always mapped together with their roles, so every lookup fetches them in the same query.
 */
public interface SpringDataApplicationUserRepository extends JpaRepository<ApplicationUserEntity, UUID> {

    @EntityGraph(attributePaths = "roles")
    Optional<ApplicationUserEntity> findByUsername(String username);

    @Override
    @EntityGraph(attributePaths = "roles")
    Optional<ApplicationUserEntity> findById(UUID id);

    @Override
    @EntityGraph(attributePaths = "roles")
    List<ApplicationUserEntity> findAll();
}
