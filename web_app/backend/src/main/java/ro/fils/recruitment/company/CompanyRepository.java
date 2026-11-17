package ro.fils.recruitment.company;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Long> {
  java.util.Optional<Company> findByJoinCodeHash(String hash);
}
