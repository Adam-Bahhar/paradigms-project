package ro.fils.notification;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "processed_events")
public class ProcessedEvent {

  @Id
  @Column(length = 36)
  public String eventId;

  public Instant processedAt;
}
