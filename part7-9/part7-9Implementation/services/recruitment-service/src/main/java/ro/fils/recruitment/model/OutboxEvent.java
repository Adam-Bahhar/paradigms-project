package ro.fils.recruitment.model;

import jakarta.persistence.*;

@Entity
@Table(name = "outbox_events")
public class OutboxEvent extends BaseEntity {

  @Column(nullable = false, unique = true, length = 36)
  public String eventId;

  @Column(nullable = false, columnDefinition = "MEDIUMTEXT")
  public String payload;

  @Column(nullable = false, length = 20)
  public String status = "PENDING";

  public int attempts;
  public java.time.Instant nextAttemptAt;
  public java.time.Instant createdAt;

  @Column(length = 200)
  public String lastError;
}
