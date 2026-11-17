package ro.fils.recruitment.jobs;

import java.math.BigDecimal;
import java.time.Instant;

/** Explicit Builder: company and author are resolved from the authenticated recruiter. */
public final class JobPostingBuilder {

  private final JobPosting draft = new JobPosting();

  public JobPostingBuilder(Long company, Long author) {
    draft.companyId = company;
    draft.authorRecruiterId = author;
  }

  public JobPostingBuilder title(String v) {
    draft.title = v;
    return this;
  }

  public JobPostingBuilder description(String v) {
    draft.description = v;
    return this;
  }

  public JobPostingBuilder requirements(String v) {
    draft.requirements = v;
    return this;
  }

  public JobPostingBuilder location(String v) {
    draft.location = v;
    return this;
  }

  public JobPostingBuilder employmentType(String v) {
    draft.employmentType = v;
    return this;
  }

  public JobPostingBuilder deadline(Instant v) {
    draft.deadline = v;
    return this;
  }

  public JobPostingBuilder salaryRange(BigDecimal min, BigDecimal max) {
    draft.salaryMin = min;
    draft.salaryMax = max;
    return this;
  }

  private boolean built;

  public JobPosting build() {
    if (built) throw new IllegalStateException(
      "Use a fresh builder for each job"
    );
    built = true;
    ro.fils.recruitment.shared.Rules.require(
      draft.title != null && !draft.title.isBlank(),
      400,
      "INVALID_INPUT",
      "title is required"
    );
    return draft;
  }
}
