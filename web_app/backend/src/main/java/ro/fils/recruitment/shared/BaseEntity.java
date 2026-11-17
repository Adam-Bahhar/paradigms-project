package ro.fils.recruitment.shared;

import jakarta.persistence.*;

@MappedSuperclass
public abstract class BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;
}
