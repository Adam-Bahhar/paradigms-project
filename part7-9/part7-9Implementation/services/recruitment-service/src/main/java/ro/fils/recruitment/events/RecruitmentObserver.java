package ro.fils.recruitment.events;

import java.util.List;

public interface RecruitmentObserver {
  List<NotificationEnvelope.Message> onEvent(RecruitmentEvent event);
}
