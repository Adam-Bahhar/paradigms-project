package ro.fils.recruitment.applications;

import ro.fils.recruitment.shared.*;

public class JobOpenHandler extends ApplicationValidationHandler {

  protected void check(ApplicationSubmissionContext c) {
    if (
      !"PUBLISHED".equals(c.job().status) ||
      c.job().deadline == null ||
      !c.now().isBefore(c.job().deadline)
    ) throw ApiException.conflict(
      "This job is no longer accepting applications."
    );
  }
}
