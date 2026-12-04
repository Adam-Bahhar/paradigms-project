package ro.fils.recruitment.applications;

import ro.fils.recruitment.shared.*;

public class DuplicateApplicationHandler extends ApplicationValidationHandler {

  protected void check(ApplicationSubmissionContext c) {
    if (c.duplicate()) throw ApiException.conflict(
      "You have already applied to this job. Reapplication is unavailable."
    );
  }
}
