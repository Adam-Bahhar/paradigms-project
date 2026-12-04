package ro.fils.recruitment.applications;

public abstract class ApplicationValidationHandler {

  private ApplicationValidationHandler next;

  public ApplicationValidationHandler linkWith(ApplicationValidationHandler n) {
    next = n;
    return n;
  }

  public final void handle(ApplicationSubmissionContext c) {
    check(c);
    if (next != null) next.handle(c);
  }

  protected abstract void check(ApplicationSubmissionContext c);
}
