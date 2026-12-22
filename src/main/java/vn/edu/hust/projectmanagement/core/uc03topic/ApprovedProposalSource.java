package vn.edu.hust.projectmanagement.core.uc03topic;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.shared.Db;

@Profile("!demo")
@Component
public class ApprovedProposalSource implements ITopicSource {
  private final Db db;

  public ApprovedProposalSource(Db db) {
    this.db = db;
  }

  public String getTopic(TopicRegistration e) {
    var proposal = found(db.one(TopicProposal.class, "registrationId=?1", e.id));
    check(proposal.canFinalize(), "Đề xuất chưa duyệt");
    return need(e.topicId);
  }
}
