package vn.edu.hust.projectmanagement.core.uc02formation;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.edu.hust.projectmanagement.core.shared.Rules;
import vn.edu.hust.projectmanagement.core.uc03topic.TopicRegistration;

@Entity(name = "RowTeamApplication")
@Table(name = "tm_team_application")
public class TeamApplication {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "round_id")
  public String roundId;

  @Column(name = "sender_id")
  public String senderId;

  @Column(name = "additional_criteria")
  public String additionalCriteria;

  public static TeamApplication fromMatches(String round) {
    var a = new TeamApplication();
    a.roundId = round;
    return a;
  }

  public void addMember(ParticipationRegistration r) {
    check(roundId.equals(r.roundId), "Sai đợt");
    r.applicationId = id;
  }

  public void removeMember(ParticipationRegistration r) {
    check(id.equals(r.applicationId), "Sai đơn");
    r.applicationId = null;
  }

  public String getMatchingInput(TopicRegistration choice) {
    return choice == null || choice.topicId == null ? id : choice.topicId;
  }

  public void changeTopic(TopicRegistration entry) {
    check(id.equals(entry.applicationId), "Sai đơn");
    senderId = entry.representativeId;
  }
}
