package vn.edu.hust.projectmanagement.core.uc02formation;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowParticipationRegistration")
@Table(name = "tm_participation_registration")
public class ParticipationRegistration {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "round_id")
  public String roundId;

  @Column(name = "student_id")
  public String studentId;

  @Column(name = "application_id")
  public String applicationId;

  @Column(name = "preferred_topic_id")
  public String preferredTopicId;

  @Column(name = "competency_id")
  public String competencyId;

  @Column(name = "preferred_role")
  public String preferredRole;

  @Column(name = "preference")
  public String preference;

  public void recordEntry(String student, String role) {
    studentId = student;
    preferredRole = need(role);
  }

  public void changePreference(String text, String topic) {
    preference = text;
    preferredTopicId = topic;
  }
}
