package vn.edu.hust.projectmanagement.core.uc03topic;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import vn.edu.hust.projectmanagement.core.shared.Rules;

@Entity(name = "RowProposalFeedback")
@Table(name = "tm_proposal_feedback")
public class ProposalFeedback {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "proposal_id")
  public String proposalId;

  @Column(name = "instructor_id")
  public String instructorId;

  @Column(name = "version")
  public int version;

  @Column(name = "decision")
  public String decision;

  @Column(name = "content")
  public String content;

  @Column(name = "at")
  public Instant at;
}
