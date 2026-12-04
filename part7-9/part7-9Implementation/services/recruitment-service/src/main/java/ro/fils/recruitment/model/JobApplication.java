package ro.fils.recruitment.model;

import jakarta.persistence.*;

@Entity
@Table(name = "applications")
public class JobApplication extends BaseEntity {

  @Column(nullable = false)
  public Long candidateId;

  @Column(nullable = false)
  public Long jobId;

  @Column(nullable = false)
  public Long cvId;

  @Column(columnDefinition = "MEDIUMTEXT", nullable = false)
  public String profileSnapshot;

  @Column(columnDefinition = "TEXT")
  public String coverLetter;

  @Column(nullable = false, length = 20)
  public String status = "SUBMITTED";

  public java.time.Instant submittedAt;
}
