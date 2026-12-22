package vn.edu.hust.projectmanagement.core.uc03topic;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!demo")
@Component
public class CatalogSource implements ITopicSource {
  public String getTopic(TopicRegistration entry) {
    return need(entry.topicId);
  }
}
