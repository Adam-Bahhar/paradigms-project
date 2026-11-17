package ro.fils.recruitment.applications;

import jakarta.persistence.*;
import ro.fils.recruitment.shared.BaseEntity;

@Entity
@Table(name = "applications")
public class JobApplication extends BaseEntity {

  public Long candidateId;
  public Long jobId;
  public Long submittedCvId;

  @Column(columnDefinition = "TEXT")
  public String submittedProfileSnapshot;

  @Column(columnDefinition = "TEXT")
  public String coverLetter;

  public String status = "SUBMITTED";
  public java.time.Instant submittedAt;

  @Version
  public long version;

  public void transitionTo(String target) {
    ro.fils.recruitment.shared.Rules.require(
      allowed(status, target),
      409,
      "INVALID_TRANSITION",
      "This application transition is not allowed"
    );
    status = target;
  }

  public static boolean terminal(String s) {
    return java.util.Set.of("HIRED", "REJECTED", "WITHDRAWN").contains(s);
  }

  public static boolean allowed(String from, String to) {
    if (terminal(from)) return false;
    if (java.util.Set.of("REJECTED", "WITHDRAWN").contains(to)) return true;
    return to.equals(
      java.util.Map.of(
        "SUBMITTED",
        "SCREENING",
        "SCREENING",
        "INTERVIEW",
        "INTERVIEW",
        "OFFERED",
        "OFFERED",
        "HIRED"
      ).get(from)
    );
  }
}
