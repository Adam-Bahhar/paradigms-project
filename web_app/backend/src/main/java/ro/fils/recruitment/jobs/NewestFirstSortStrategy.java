package ro.fils.recruitment.jobs;

import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class NewestFirstSortStrategy implements JobSortStrategy {

  public List<JobPosting> sort(List<JobPosting> jobs) {
    return jobs
      .stream()
      .sorted(
        Comparator.comparing((JobPosting j) -> j.publishedAt)
          .reversed()
          .thenComparing(j -> j.id)
      )
      .toList();
  }
}
