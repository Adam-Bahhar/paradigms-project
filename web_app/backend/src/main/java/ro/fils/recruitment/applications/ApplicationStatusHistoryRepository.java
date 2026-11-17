package ro.fils.recruitment.applications;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationStatusHistoryRepository
  extends JpaRepository<ApplicationStatusHistory, Long>
{
  java.util.List<ApplicationStatusHistory> findByApplicationIdOrderByChangedAtAscIdAsc(
    Long id
  );
}
