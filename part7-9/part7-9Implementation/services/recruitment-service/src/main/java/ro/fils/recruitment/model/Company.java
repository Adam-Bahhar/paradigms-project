package ro.fils.recruitment.model;

import jakarta.persistence.*;

@Entity
@Table(name = "companies")
public class Company extends BaseEntity {

  @Column(nullable = false, length = 160)
  public String name;

  @Column(columnDefinition = "TEXT")
  public String description;

  @Column(length = 160)
  public String location;

  @Column(length = 500)
  public String website;

  @Column(nullable = false, unique = true, length = 64)
  public String joinCodeHash;
}
