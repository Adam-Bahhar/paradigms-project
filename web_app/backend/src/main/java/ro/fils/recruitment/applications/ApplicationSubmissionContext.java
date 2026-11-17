package ro.fils.recruitment.applications;

import java.time.Instant;
import ro.fils.recruitment.candidates.*;
import ro.fils.recruitment.jobs.JobPosting;

public record ApplicationSubmissionContext(
  CandidateProfile candidate,
  JobPosting job,
  CvDocument cv,
  Instant now
) {}
