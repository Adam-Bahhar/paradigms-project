package ro.fils.recruitment.candidates;

import jakarta.persistence.*;
import ro.fils.recruitment.shared.BaseEntity;

@Entity
@Table(name = "cv_documents")
public class CvDocument extends BaseEntity {

  public Long candidateId;
  public String storageKey;
  public String originalName;
  public long sizeBytes;
  public java.time.Instant uploadedAt;
}
