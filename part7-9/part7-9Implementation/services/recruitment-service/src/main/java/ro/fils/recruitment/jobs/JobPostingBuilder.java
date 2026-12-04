package ro.fils.recruitment.jobs;

import java.math.BigDecimal;
import java.time.Instant;
import ro.fils.recruitment.model.JobPosting;

public final class JobPostingBuilder {

  private final JobPosting job = new JobPosting();
  private boolean used;

  public JobPostingBuilder(Long companyId, Long authorId) {
    if (
      companyId == null || authorId == null
    ) throw new IllegalArgumentException("Company and author are required");
    job.companyId = companyId;
    job.authorId = authorId;
  }

  private void writable() {
    if (used) throw new IllegalStateException("Builder already used");
  }

  public JobPostingBuilder title(String x) {
    writable();
    job.title = x;
    return this;
  }

  public JobPostingBuilder description(String x) {
    writable();
    job.description = x;
    return this;
  }

  public JobPostingBuilder requirements(String x) {
    writable();
    job.requirements = x;
    return this;
  }

  public JobPostingBuilder location(String x) {
    writable();
    job.location = x;
    return this;
  }

  public JobPostingBuilder employmentType(String x) {
    writable();
    job.employmentType = x;
    return this;
  }

  public JobPostingBuilder deadline(Instant x) {
    writable();
    job.deadline = x;
    return this;
  }

  public JobPostingBuilder salaryRange(BigDecimal min, BigDecimal max) {
    writable();
    job.salaryMin = min;
    job.salaryMax = max;
    return this;
  }

  public JobPosting build() {
    writable();
    used = true;
    return job;
  }
}
