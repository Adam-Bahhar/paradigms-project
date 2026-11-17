package ro.fils.recruitment.applications;

import static ro.fils.recruitment.shared.Rules.*;

public class ProfileCompleteHandler extends ApplicationValidationHandler {

  protected void check(ApplicationSubmissionContext c) {
    require(
      c.candidate().isComplete() &&
        c.cv() != null &&
        c.cv().candidateId.equals(c.candidate().id),
      400,
      "PROFILE_INCOMPLETE",
      "Complete your profile summary and upload a PDF CV before applying"
    );
  }
}
