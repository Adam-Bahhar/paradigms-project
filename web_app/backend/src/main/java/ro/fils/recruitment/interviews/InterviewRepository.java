package ro.fils.recruitment.interviews;

import org.springframework.data.jpa.repository.JpaRepository;

public interface InterviewRepository extends JpaRepository<Interview, Long> {
  java.util.List<Interview> findByApplicationIdOrderByStartAtAsc(Long id);
  java.util.List<Interview> findByStatusAndStartAtGreaterThanAndStartAtLessThanEqual(
    String status,
    java.time.Instant now,
    java.time.Instant end
  );
}
