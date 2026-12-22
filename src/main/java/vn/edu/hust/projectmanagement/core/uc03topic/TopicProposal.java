package vn.edu.hust.projectmanagement.core.uc03topic;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Set;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowTopicProposal")
@Table(name = "tm_topic_proposal")
public class TopicProposal {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "registration_id")
  public String registrationId;

  @Column(name = "content")
  public String content;

  @Column(name = "version")
  public int version;

  @Column(name = "status")
  public String status;

  public void send(String text) {
    content = need(text);
    version++;
    status = "SUBMITTED";
  }

  public void reviseAndResubmit(String text) {
    check(canResubmit(), "Không được gửi lại");
    send(text);
  }

  public void recordFeedback(String decision) {
    check(
        "SUBMITTED".equals(status) && Set.of("APPROVED", "REJECTED").contains(need(decision)),
        "Sai quyết định");
    status = decision;
  }

  public boolean canResubmit() {
    return "REJECTED".equals(status);
  }

  public boolean canFinalize() {
    return "APPROVED".equals(status);
  }
}
