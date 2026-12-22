package vn.edu.hust.projectmanagement.core.uc06review;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public interface IReviewRepository {
  ReviewRound round(String id);

  /** Locks the round row for the rest of the transaction. */
  ReviewRound lockRound(String id);

  List<ReviewRound> rounds(String project);

  void addRound(ReviewRound r, List<Criterion> criteria);

  List<Criterion> criteria(String round);

  ReviewForm form(String round, String sender, String recipient);

  List<ReviewForm> forms(String round);

  /** Saves the form and replaces its details with the given scores. */
  void saveForm(ReviewForm f, Map<String, Double> scores);

  /** Details of the round, or only of one sender's forms when sender is not null. */
  List<ReviewDetail> details(String round, String sender);

  void saveResults(List<ReviewResult> results, List<CriterionResult> parts);

  List<ReviewResult> results(String round);

  List<CriterionResult> criterionResults(String round);

  FinalReview finalOf(String project, String member);

  void addFinal(FinalReview f);

  List<ReviewResult> finals(String project, Instant at);
}
