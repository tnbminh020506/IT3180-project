package vn.edu.hust.projectmanagement.core.uc06review;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity(name = "RowReviewDetail")
@Table(name = "tm_review_detail")
public class ReviewDetail {
  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "form_id")
  public String formId;

  @Column(name = "criterion_id")
  public String criterionId;

  @Column(name = "score")
  public double score;
}
