package ro.fils.recruitment.jobs;

import org.springframework.data.jpa.repository.JpaRepository;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {
  java.util.List<JobPosting> findByCompanyId(Long id);

  @org.springframework.data.jpa.repository.Lock(
    jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
  )
  @org.springframework.data.jpa.repository.Query(
    "select j from JobPosting j where j.id=:id"
  )
  java.util.Optional<JobPosting> lockById(
    @org.springframework.data.repository.query.Param("id") Long id
  );
}
