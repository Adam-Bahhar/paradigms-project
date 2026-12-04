package ro.fils.recruitment.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ro.fils.recruitment.model.UserAccount;

public interface UserAccountRepository
  extends JpaRepository<UserAccount, Long>
{
  java.util.Optional<UserAccount> findByEmail(String email);
  java.util.List<UserAccount> findByCompanyId(Long companyId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from UserAccount e where e.id=:id")
  java.util.Optional<UserAccount> lockById(@Param("id") Long id);
}
