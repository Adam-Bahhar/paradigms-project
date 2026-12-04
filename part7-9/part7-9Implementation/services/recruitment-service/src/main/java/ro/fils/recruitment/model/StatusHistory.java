package ro.fils.recruitment.model;

import jakarta.persistence.*;

@Entity
@Table(name = "application_history")
public class StatusHistory extends BaseEntity {

  @Column(nullable = false)
  public Long applicationId;

  @Column(length = 20)
  public String fromStatus;

  @Column(nullable = false, length = 20)
  public String toStatus;

  @Column(nullable = false)
  public Long actorId;

  public java.time.Instant occurredAt;

  @Column(length = 1000)
  public String reason;
}
