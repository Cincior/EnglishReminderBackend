package pl.cinkus.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.cinkus.backend.entity.Category;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
    Optional<Category> findByOwnerIdIsNullAndNameIgnoreCase(String name);

    boolean existsByOwnerIdAndNameIgnoreCase(UUID ownerId, String name);

    boolean existsByOwnerIdAndNameIgnoreCaseAndIdNot(UUID ownerId, String name, UUID id);

    boolean existsByOwnerIdIsNullAndNameIgnoreCase(String name);

    List<Category> findAllByOwnerIdOrOwnerIdIsNullOrderByNameAsc(UUID ownerId);
}
