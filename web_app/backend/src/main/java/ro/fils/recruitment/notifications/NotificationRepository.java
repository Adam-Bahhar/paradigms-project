package ro.fils.recruitment.notifications;

import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository
  extends JpaRepository<Notification, Long>
{
  java.util.List<Notification> findByRecipientUserIdOrderByCreatedAtDescIdDesc(
    Long id
  );
  long countByRecipientUserIdAndReadAtIsNull(Long id);
  boolean existsByReminderKey(String key);
}
