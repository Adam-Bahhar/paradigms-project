package ro.fils.recruitment.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ro.fils.recruitment.model.OutboxEvent;

public interface OutboxEventRepository
  extends JpaRepository<OutboxEvent, Long>
{
  java.util.List<OutboxEvent> findTop25ByStatusAndNextAttemptAtLessThanEqualOrderById(
    String status,
    java.time.Instant now
  );

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from OutboxEvent e where e.id=:id")
  java.util.Optional<OutboxEvent> lockById(@Param("id") Long id);
}
