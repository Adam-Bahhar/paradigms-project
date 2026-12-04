package ro.fils.recruitment.jobs;

import java.util.*;
import ro.fils.recruitment.model.JobPosting;

public final class DeadlineSoonestSortStrategy implements JobSortStrategy {

  public Comparator<JobPosting> comparator() {
    return Comparator.comparing((JobPosting j) -> j.deadline).thenComparing(
      j -> j.id
    );
  }
}
