package ro.fils.recruitment.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ro.fils.recruitment.model.JobPosting;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {
  java.util.List<JobPosting> findByCompanyId(Long companyId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from JobPosting e where e.id=:id")
  java.util.Optional<JobPosting> lockById(@Param("id") Long id);
}
