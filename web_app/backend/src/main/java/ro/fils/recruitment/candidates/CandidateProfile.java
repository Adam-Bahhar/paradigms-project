package ro.fils.recruitment.candidates;

import jakarta.persistence.*;
import ro.fils.recruitment.shared.BaseEntity;

@Entity
@Table(name = "candidate_profiles")
public class CandidateProfile extends BaseEntity {

  public Long userId;

  @Column(columnDefinition = "TEXT")
  public String summary;

  @Column(columnDefinition = "TEXT")
  public String skills;

  @Column(columnDefinition = "TEXT")
  public String education;

  @Column(columnDefinition = "TEXT")
  public String experience;

  public Long currentCvId;

  public boolean isComplete() {
    return summary != null && !summary.isBlank() && currentCvId != null;
  }
}
