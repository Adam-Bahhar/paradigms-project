package ro.fils.recruitment.model;

import jakarta.persistence.*;

@Entity
@Table(name = "jobs")
public class JobPosting extends BaseEntity {

  @Column(nullable = false)
  public Long companyId;

  @Column(nullable = false)
  public Long authorId;

  @Column(length = 160)
  public String title;

  @Column(columnDefinition = "TEXT")
  public String description;

  @Column(columnDefinition = "TEXT")
  public String requirements;

  @Column(length = 160)
  public String location;

  @Column(length = 30)
  public String employmentType;

  public java.time.Instant deadline;
  public java.time.Instant publishedAt;

  @Column(precision = 12, scale = 2)
  public java.math.BigDecimal salaryMin;

  @Column(precision = 12, scale = 2)
  public java.math.BigDecimal salaryMax;

  @Column(nullable = false, length = 20)
  public String status = "DRAFT";
}
