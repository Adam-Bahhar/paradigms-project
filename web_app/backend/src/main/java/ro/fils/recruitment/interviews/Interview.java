package ro.fils.recruitment.interviews;

import jakarta.persistence.*;
import ro.fils.recruitment.shared.BaseEntity;

@Entity
@Table(name = "interviews")
public class Interview extends BaseEntity {

  public Long applicationId;
  public Long interviewerRecruiterId;
  public java.time.Instant startAt;
  public java.time.Instant endAt;
  public String displayZone;
  public String mode;
  public String meetingDetails;
  public String status = "SCHEDULED";

  @Column(columnDefinition = "TEXT")
  public String privateFeedback;

  public long scheduleVersion = 1;

  @Version
  public long version;

  public void cancel() {
    status = "CANCELLED";
  }

  public void complete(String feedback) {
    status = "COMPLETED";
    privateFeedback = feedback;
  }

  public void reschedule(
    java.time.Instant start,
    java.time.Instant end,
    String zone
  ) {
    startAt = start;
    endAt = end;
    displayZone = zone;
    scheduleVersion++;
  }
}
