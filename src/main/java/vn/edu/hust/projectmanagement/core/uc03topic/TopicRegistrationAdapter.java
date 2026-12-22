package vn.edu.hust.projectmanagement.core.uc03topic;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!demo")
@Component
public class TopicRegistrationAdapter implements ITopicRegistration {
  private final CatalogRegistrationService catalog;
  private final ProposalService proposals;

  public TopicRegistrationAdapter(CatalogRegistrationService catalog, ProposalService proposals) {
    this.catalog = catalog;
    this.proposals = proposals;
  }

  public Object registerTopic(String app, TopicRequest c) {
    check((c.topicId() == null) != (c.proposal() == null), "Chọn đúng một đề tài");
    return c.topicId() == null
        ? proposals.send(app, c.proposal())
        : catalog.recordEntry(app, c.topicId());
  }
}
