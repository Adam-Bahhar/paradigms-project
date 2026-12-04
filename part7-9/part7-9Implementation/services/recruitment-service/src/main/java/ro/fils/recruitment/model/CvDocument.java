package ro.fils.recruitment.model;

import jakarta.persistence.*;

@Entity
@Table(name = "cv_documents")
public class CvDocument extends BaseEntity {

  @Column(nullable = false)
  public Long ownerId;

  @Column(nullable = false, length = 100)
  public String storageName;

  @Column(nullable = false, length = 200)
  public String originalName;

  public long byteSize;

  @Column(length = 64)
  public String sha256;

  public java.time.Instant uploadedAt;
}
