package ro.fils.recruitment.applications;

import static ro.fils.recruitment.shared.Rules.*;

public class DuplicateApplicationHandler extends ApplicationValidationHandler {

  private final JobApplicationRepository applications;

  public DuplicateApplicationHandler(JobApplicationRepository r) {
    applications = r;
  }

  protected void check(ApplicationSubmissionContext c) {
    require(
      !applications.existsByCandidateIdAndJobId(c.candidate().id, c.job().id),
      409,
      "ALREADY_APPLIED",
      "You have already applied to this job"
    );
  }
}
