package vn.edu.hust.projectmanagement.core.uc03topic;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc02formation.ProjectTeam;

@Profile("!demo")
@Component
public class TopicAllocationService {
  public Project assign(ProjectTeam t, TopicRegistration r) {
    return Project.createAfterFinalization(t, r);
  }
}
