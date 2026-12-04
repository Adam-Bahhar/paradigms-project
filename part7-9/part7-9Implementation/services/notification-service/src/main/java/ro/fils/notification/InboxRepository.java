package ro.fils.notification;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InboxRepository extends JpaRepository<InboxItem, Long> {
  List<InboxItem> findByRecipientIdOrderByOccurredAtDescIdDesc(
    Long recipientId
  );
  long countByRecipientIdAndReadAtIsNull(Long recipientId);
  Optional<InboxItem> findByIdAndRecipientId(Long id, Long recipientId);
}
