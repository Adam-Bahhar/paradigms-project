package ro.fils.recruitment.jobs;

import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class DeadlineSoonestSortStrategy implements JobSortStrategy {

  public List<JobPosting> sort(List<JobPosting> jobs) {
    return jobs
      .stream()
      .sorted(
        Comparator.comparing((JobPosting j) -> j.deadline).thenComparing(
          j -> j.id
        )
      )
      .toList();
  }
}
