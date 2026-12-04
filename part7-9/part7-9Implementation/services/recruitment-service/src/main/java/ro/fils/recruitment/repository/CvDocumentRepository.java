package ro.fils.recruitment.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ro.fils.recruitment.model.CvDocument;

public interface CvDocumentRepository extends JpaRepository<CvDocument, Long> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from CvDocument e where e.id=:id")
  java.util.Optional<CvDocument> lockById(@Param("id") Long id);
}
