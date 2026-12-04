package ro.fils.recruitment.model;

import jakarta.persistence.*;

@Entity
@Table(name = "reminder_records")
public class ReminderRecord extends BaseEntity {

  @Column(nullable = false)
  public Long interviewId;

  public long scheduleVersion;

  @Column(nullable = false)
  public Long recipientId;
}
