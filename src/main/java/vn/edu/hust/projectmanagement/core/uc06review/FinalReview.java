package vn.edu.hust.projectmanagement.core.uc06review;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity(name = "RowFinalReview")
@Table(name = "tm_final_review")
@IdClass(FinalReview.Key.class)
public class FinalReview {
  public record Key(String projectId, String memberId) implements java.io.Serializable {}

  @Id
  @Column(name = "project_id")
  public String projectId;

  @Id
  @Column(name = "member_id")
  public String memberId;

  @Column(name = "result_id")
  public String resultId;

  @Column(name = "confirmed_at")
  public Instant confirmedAt;
}
