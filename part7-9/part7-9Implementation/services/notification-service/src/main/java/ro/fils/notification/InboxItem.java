package ro.fils.notification;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notifications")
public class InboxItem {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @Column(nullable = false, length = 36)
  public String eventId;

  @Column(nullable = false)
  public Long recipientId;

  @Column(nullable = false, length = 80)
  public String type;

  @Column(nullable = false, length = 160)
  public String title;

  @Column(nullable = false, length = 1000)
  public String body;

  @Column(nullable = false, length = 20)
  public String targetType;

  @Column(nullable = false)
  public Long targetId;

  public Instant occurredAt;
  public Instant readAt;
}
