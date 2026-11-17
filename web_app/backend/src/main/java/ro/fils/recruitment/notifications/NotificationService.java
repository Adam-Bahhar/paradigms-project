package ro.fils.recruitment.notifications;

import static ro.fils.recruitment.shared.Rules.*;

import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import ro.fils.recruitment.identity.*;

@Service
public class NotificationService {

  private final NotificationRepository notes;
  private final IdentityService identity;
  private final Clock clock;

  public NotificationService(
    NotificationRepository n,
    IdentityService i,
    Clock c
  ) {
    notes = n;
    identity = i;
    clock = c;
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public Notification create(
    Long recipient,
    String type,
    String message,
    String targetType,
    Long targetId
  ) {
    var n = new Notification();
    n.recipientUserId = recipient;
    n.type = type;
    n.message = message;
    n.targetType = targetType;
    n.targetId = targetId;
    n.createdAt = clock.instant();
    return notes.saveAndFlush(n);
  }

  public Map<String, Object> dto(Notification n) {
    return map(
      "id",
      n.id,
      "type",
      n.type,
      "message",
      n.message,
      "targetType",
      n.targetType,
      "targetId",
      n.targetId,
      "createdAt",
      n.createdAt,
      "readAt",
      n.readAt
    );
  }

  public Object listMine(boolean unreadOnly) {
    return notes
      .findByRecipientUserIdOrderByCreatedAtDescIdDesc(
        identity.currentUser().id
      )
      .stream()
      .filter(n -> !unreadOnly || n.readAt == null)
      .map(this::dto)
      .toList();
  }

  public long unreadCount() {
    return notes.countByRecipientUserIdAndReadAtIsNull(
      identity.currentUser().id
    );
  }

  @Transactional
  public void markRead(Long id) {
    var n = found(notes.findById(id));
    require(
      n.recipientUserId.equals(identity.currentUser().id),
      403,
      "FORBIDDEN",
      "This notification is private"
    );
    n.markRead(clock.instant());
    notes.save(n);
  }
}
