package ro.fils.recruitment.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ro.fils.recruitment.model.ReminderRecord;

public interface ReminderRecordRepository
  extends JpaRepository<ReminderRecord, Long>
{
  boolean existsByInterviewIdAndScheduleVersionAndRecipientId(
    Long interviewId,
    long scheduleVersion,
    Long recipientId
  );

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from ReminderRecord e where e.id=:id")
  java.util.Optional<ReminderRecord> lockById(@Param("id") Long id);
}
