package ro.fils.recruitment.applications;

import ro.fils.recruitment.shared.*;

public class ProfileCompleteHandler extends ApplicationValidationHandler {

  protected void check(ApplicationSubmissionContext c) {
    if (
      Rules.blank(c.candidate().name) ||
      Rules.blank(c.candidate().summary) ||
      !c.validCv()
    ) throw ApiException.bad(
      "Add your name, professional summary and a valid PDF CV before applying."
    );
  }
}
