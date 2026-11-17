package ro.fils.recruitment.company;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RecruiterProfileRepository
  extends JpaRepository<RecruiterProfile, Long>
{
  java.util.Optional<RecruiterProfile> findByUserId(Long id);
  java.util.List<RecruiterProfile> findByCompanyId(Long id);
}
