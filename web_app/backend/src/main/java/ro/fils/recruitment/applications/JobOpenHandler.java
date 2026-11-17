package ro.fils.recruitment.applications;

import static ro.fils.recruitment.shared.Rules.*;

public class JobOpenHandler extends ApplicationValidationHandler {

  protected void check(ApplicationSubmissionContext c) {
    require(
      c.job().isAvailable(c.now()),
      409,
      "JOB_UNAVAILABLE",
      "This job is closed or its deadline has passed"
    );
  }
}
