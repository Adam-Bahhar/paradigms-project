package ro.fils.recruitment.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ro.fils.recruitment.model.StatusHistory;

public interface StatusHistoryRepository
  extends JpaRepository<StatusHistory, Long>
{
  java.util.List<StatusHistory> findByApplicationIdOrderByOccurredAtAscIdAsc(
    Long id
  );

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from StatusHistory e where e.id=:id")
  java.util.Optional<StatusHistory> lockById(@Param("id") Long id);
}
