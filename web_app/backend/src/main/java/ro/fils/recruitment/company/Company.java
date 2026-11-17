package ro.fils.recruitment.company;

import jakarta.persistence.*;
import ro.fils.recruitment.shared.BaseEntity;

@Entity
@Table(name = "companies")
public class Company extends BaseEntity {

  public String name;

  @Column(columnDefinition = "TEXT")
  public String description;

  public String location;
  public String website;
  public String joinCodeHash;
}
