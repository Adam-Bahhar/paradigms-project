package ro.fils.recruitment.jobs;

import java.util.List;

public interface JobSortStrategy {
  List<JobPosting> sort(List<JobPosting> jobs);
}
