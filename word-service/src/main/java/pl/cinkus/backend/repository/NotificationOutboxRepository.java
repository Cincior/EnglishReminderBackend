package pl.cinkus.backend.repository;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.cinkus.backend.entity.NotificationOutbox;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface NotificationOutboxRepository extends JpaRepository<NotificationOutbox, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select o
        from NotificationOutbox o
        join fetch o.notification n
        join fetch n.word
        where o.isPublished = false
          and o.isFailed = false
          and (
              o.isPublishing = false
              or o.publishingSince is null
              or o.publishingSince <= :leaseExpiredBefore
          )
        """)
    List<NotificationOutbox> findPendingForPublishing(
            @Param("leaseExpiredBefore") Instant leaseExpiredBefore
    );
}
