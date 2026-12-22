package vn.edu.hust.projectmanagement.core.uc03topic;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowTopicRegistrationRound")
@Table(name = "tm_topic_registration_round")
public class TopicRegistrationRound {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "course_id")
  public String courseId;

  @Column(name = "formation_round_id")
  public String formationRoundId;

  @Column(name = "opened_at")
  public Instant openedAt;

  @Column(name = "closed_at")
  public Instant closedAt;

  @Column(name = "allow_proposals")
  public boolean allowProposals;

  public boolean acceptsRegistrations(Instant at) {
    return in(at, openedAt, closedAt);
  }

  public void open(Instant from, Instant to) {
    check(need(from).isBefore(need(to)), "Sai thời hạn");
    openedAt = from;
    closedAt = to;
  }

  public void close() {
    closedAt = now();
  }
}
