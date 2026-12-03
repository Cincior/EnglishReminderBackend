package pl.cinkus.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.cinkus.backend.entity.Category;
import pl.cinkus.backend.entity.WordData;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WordDataRepository extends JpaRepository<WordData, UUID> {
    List<WordData> findByOwnerId(UUID ownerId);
    Optional<WordData> findFirstByOwnerIdAndWord(UUID ownerId, String word);
    Optional<WordData> findByOwnerIdAndId(UUID ownerId, UUID wordId);

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE WordData word
            SET word.category = :fallbackCategory
            WHERE word.ownerId = :ownerId AND word.category.id = :categoryId
            """)
    int reassignCategory(
            @Param("ownerId") UUID ownerId,
            @Param("categoryId") UUID categoryId,
            @Param("fallbackCategory") Category fallbackCategory
    );
}
