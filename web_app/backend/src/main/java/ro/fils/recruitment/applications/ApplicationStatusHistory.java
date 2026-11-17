package ro.fils.recruitment.applications;

import jakarta.persistence.*;
import ro.fils.recruitment.shared.BaseEntity;

@Entity
@Table(name = "application_status_history")
public class ApplicationStatusHistory extends BaseEntity {

  public Long applicationId;
  public String oldStatus;
  public String newStatus;
  public Long actorUserId;
  public java.time.Instant changedAt;
  public String reason;
}
