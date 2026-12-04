package ro.fils.recruitment.applications;

import java.time.Instant;
import ro.fils.recruitment.model.*;

public record ApplicationSubmissionContext(
  UserAccount candidate,
  JobPosting job,
  boolean validCv,
  boolean duplicate,
  Instant now
) {}
