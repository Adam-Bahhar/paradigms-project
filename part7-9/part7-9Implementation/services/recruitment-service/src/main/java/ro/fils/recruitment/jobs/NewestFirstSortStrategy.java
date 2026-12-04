package ro.fils.recruitment.jobs;

import java.util.*;
import ro.fils.recruitment.model.JobPosting;

public final class NewestFirstSortStrategy implements JobSortStrategy {

  public Comparator<JobPosting> comparator() {
    return Comparator.comparing((JobPosting j) -> j.publishedAt)
      .reversed()
      .thenComparing(j -> j.id);
  }
}
