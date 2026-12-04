package ro.fils.recruitment.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ro.fils.recruitment.model.Interview;

public interface InterviewRepository extends JpaRepository<Interview, Long> {
  java.util.List<Interview> findByApplicationId(Long id);
  java.util.List<Interview> findByApplicationIdIn(
    java.util.Collection<Long> ids
  );
  java.util.List<Interview> findByStatusAndStartsAtAfterAndStartsAtLessThanEqual(
    String status,
    java.time.Instant now,
    java.time.Instant end
  );

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from Interview e where e.id=:id")
  java.util.Optional<Interview> lockById(@Param("id") Long id);
}
