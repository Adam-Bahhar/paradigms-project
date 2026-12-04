package ro.fils.recruitment.model;

import jakarta.persistence.*;

@Entity
@Table(name = "interviews")
public class Interview extends BaseEntity {

  @Column(nullable = false)
  public Long applicationId;

  @Column(nullable = false)
  public Long recruiterId;

  public java.time.Instant startsAt;
  public java.time.Instant endsAt;

  @Column(length = 80)
  public String timeZone;

  @Column(length = 20)
  public String mode;

  @Column(length = 500)
  public String details;

  @Column(nullable = false, length = 20)
  public String status = "SCHEDULED";

  @Column(columnDefinition = "TEXT")
  public String feedback;

  public long scheduleVersion = 1;
}
