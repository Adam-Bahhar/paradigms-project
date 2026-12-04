package ro.fils.recruitment.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ro.fils.recruitment.model.JobApplication;

public interface JobApplicationRepository
  extends JpaRepository<JobApplication, Long>
{
  boolean existsByCandidateIdAndJobId(Long candidateId, Long jobId);
  java.util.List<JobApplication> findByCandidateId(Long candidateId);
  java.util.List<JobApplication> findByJobIdIn(
    java.util.Collection<Long> jobIds
  );

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from JobApplication e where e.id=:id")
  java.util.Optional<JobApplication> lockById(@Param("id") Long id);
}
