package ro.fils.recruitment.company;

import jakarta.persistence.*;
import ro.fils.recruitment.shared.BaseEntity;

@Entity
@Table(name = "recruiter_profiles")
public class RecruiterProfile extends BaseEntity {

  public Long userId;
  public Long companyId;
}
