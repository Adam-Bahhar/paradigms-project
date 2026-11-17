package ro.fils.recruitment.notifications;

public interface RecruitmentObserver {
  void onEvent(RecruitmentEvent event);
}
