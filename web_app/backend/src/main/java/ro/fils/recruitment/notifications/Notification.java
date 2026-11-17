package ro.fils.recruitment.notifications;

import jakarta.persistence.*;
import ro.fils.recruitment.shared.BaseEntity;

@Entity
@Table(name = "notifications")
public class Notification extends BaseEntity {

  public Long recipientUserId;
  public String type;
  public String message;
  public String targetType;
  public Long targetId;
  public java.time.Instant createdAt;
  public java.time.Instant readAt;
  public String reminderKey;

  public void markRead(java.time.Instant now) {
    if (readAt == null) readAt = now;
  }
}
