package vn.edu.hust.projectmanagement.core.uc03topic;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowTopicRegistration")
@Table(name = "tm_topic_registration")
public class TopicRegistration {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "application_id")
  public String applicationId;

  @Column(name = "round_id")
  public String roundId;

  @Column(name = "representative_id")
  public String representativeId;

  @Column(name = "topic_id")
  public String topicId;

  @Column(name = "status")
  public String status;

  public void recordFinalization(String topic) {
    topicId = need(topic);
    status = "FINAL";
  }

  public boolean canModify(String student) {
    return !"FINAL".equals(status) && student.equals(representativeId);
  }

  public void changeTopic(String topic) {
    topicId = need(topic);
  }
}
