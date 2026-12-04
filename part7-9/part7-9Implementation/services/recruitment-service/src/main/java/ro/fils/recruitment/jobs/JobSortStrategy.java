package ro.fils.recruitment.jobs;

import java.util.*;
import ro.fils.recruitment.model.JobPosting;

public interface JobSortStrategy {
  Comparator<JobPosting> comparator();

  default List<JobPosting> sort(List<JobPosting> jobs) {
    return jobs.stream().sorted(comparator()).toList();
  }
}
