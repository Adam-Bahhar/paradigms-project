package ro.fils.recruitment.applications;

import org.springframework.data.jpa.repository.JpaRepository;

public interface JobApplicationRepository
  extends JpaRepository<JobApplication, Long>
{
  boolean existsByCandidateIdAndJobId(Long candidate, Long job);
  java.util.List<JobApplication> findByCandidateId(Long id);
  java.util.List<JobApplication> findByJobId(Long id);

  @org.springframework.data.jpa.repository.Lock(
    jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
  )
  @org.springframework.data.jpa.repository.Query(
    "select a from JobApplication a where a.id=:id"
  )
  java.util.Optional<JobApplication> lockById(
    @org.springframework.data.repository.query.Param("id") Long id
  );
}
