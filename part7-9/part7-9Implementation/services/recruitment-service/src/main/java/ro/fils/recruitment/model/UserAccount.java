package ro.fils.recruitment.model;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class UserAccount extends BaseEntity {

  @Column(nullable = false, unique = true, length = 254)
  public String email;

  @Column(nullable = false, length = 100)
  public String passwordHash;

  @Column(nullable = false, length = 120)
  public String name;

  @Column(nullable = false, length = 20)
  public String role;

  public Long companyId;

  @Column(columnDefinition = "TEXT")
  public String summary;

  @Column(columnDefinition = "TEXT")
  public String skills;

  @Column(columnDefinition = "TEXT")
  public String education;

  @Column(columnDefinition = "TEXT")
  public String experience;

  public Long cvId;
}
