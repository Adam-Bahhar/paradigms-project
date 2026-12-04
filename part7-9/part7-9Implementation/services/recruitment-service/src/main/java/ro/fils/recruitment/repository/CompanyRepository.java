package ro.fils.recruitment.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ro.fils.recruitment.model.Company;

public interface CompanyRepository extends JpaRepository<Company, Long> {
  java.util.Optional<Company> findByJoinCodeHash(String hash);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from Company e where e.id=:id")
  java.util.Optional<Company> lockById(@Param("id") Long id);
}
