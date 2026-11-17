package ro.fils.recruitment.candidates;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CandidateProfileRepository
  extends JpaRepository<CandidateProfile, Long>
{
  java.util.Optional<CandidateProfile> findByUserId(Long id);
}
