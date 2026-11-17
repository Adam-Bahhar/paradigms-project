package ro.fils.recruitment.identity;

import jakarta.persistence.*;
import ro.fils.recruitment.shared.BaseEntity;

@Entity
@Table(name = "users")
public class User extends BaseEntity {

  public String email;
  public String passwordHash;
  public String name;
  public String role;
}
