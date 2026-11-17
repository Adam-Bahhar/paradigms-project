package ro.fils.recruitment.jobs;

import jakarta.persistence.*;
import ro.fils.recruitment.shared.BaseEntity;

@Entity
@Table(name = "job_postings")
public class JobPosting extends BaseEntity {

  public Long companyId;
  public Long authorRecruiterId;
  public String title;

  @Column(columnDefinition = "TEXT")
  public String description;

  @Column(columnDefinition = "TEXT")
  public String requirements;

  public String location;
  public String employmentType;

  @Column(precision = 12, scale = 2)
  public java.math.BigDecimal salaryMin;

  @Column(precision = 12, scale = 2)
  public java.math.BigDecimal salaryMax;

  public String status = "DRAFT";
  public java.time.Instant publishedAt;
  public java.time.Instant deadline;

  @Version
  public long version;

  public boolean isAvailable(java.time.Instant now) {
    return (
      "PUBLISHED".equals(status) && deadline != null && now.isBefore(deadline)
    );
  }

  public void publish(java.time.Instant now) {
    ro.fils.recruitment.shared.Rules.require(
      "DRAFT".equals(status),
      409,
      "INVALID_STAGE",
      "Only drafts can be published"
    );
    validatePublication(now);
    status = "PUBLISHED";
    publishedAt = now;
  }

  public void validatePublication(java.time.Instant now) {
    ro.fils.recruitment.shared.Rules.require(
      title != null &&
        !title.isBlank() &&
        description != null &&
        !description.isBlank() &&
        requirements != null &&
        !requirements.isBlank() &&
        location != null &&
        !location.isBlank() &&
        employmentType != null &&
        deadline != null &&
        deadline.isAfter(now),
      400,
      "INCOMPLETE_JOB",
      "Complete all publication fields and choose a future deadline"
    );
  }

  public void close() {
    ro.fils.recruitment.shared.Rules.require(
      "PUBLISHED".equals(status),
      409,
      "INVALID_STAGE",
      "Only published jobs can be closed"
    );
    status = "CLOSED";
  }
}
