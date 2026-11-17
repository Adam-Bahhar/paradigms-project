package ro.fils.recruitment.applications;

public abstract class ApplicationValidationHandler {

  private ApplicationValidationHandler next;

  public ApplicationValidationHandler setNext(
    ApplicationValidationHandler handler
  ) {
    next = handler;
    return handler;
  }

  public final void handle(ApplicationSubmissionContext context) {
    check(context);
    if (next != null) next.handle(context);
  }

  protected abstract void check(ApplicationSubmissionContext context);
}
