package vn.edu.hust.projectmanagement.core.uc06review;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import vn.edu.hust.projectmanagement.core.uc06review.IProjectAccessReader.Member;

/** Coverage and aggregation of ProjectManagementBackend (CoverageChecker, ReviewAggregator). */
final class ReviewAggregator {
  record Pair(String sender, String recipient) {}

  record Coverage(Set<Pair> expected, Set<Pair> missing) {}

  record Outcome(List<ReviewResult> results, List<CriterionResult> parts) {}

  private ReviewAggregator() {}

  /** Every member reviews every other member of the team. */
  static Coverage coverage(List<Member> members, List<ReviewForm> forms) {
    var expected = new HashSet<Pair>();
    for (var a : members)
      for (var b : members) if (!a.id().equals(b.id())) expected.add(new Pair(a.id(), b.id()));
    var missing = new HashSet<>(expected);
    forms.forEach(f -> missing.remove(new Pair(f.senderId, f.recipientId)));
    return new Coverage(expected, missing);
  }

  /**
   * Mean of the scores rounded to 2 decimals, null when there is none (a missing review is not 0).
   * Sorted first: summing in row order made the rounded mean depend on that order at .xx5.
   */
  static Double mean(List<Double> scores) {
    return scores.isEmpty()
        ? null
        : Rules.round(scores.stream().sorted().mapToDouble(Double::doubleValue).sum() / scores.size());
  }

  /** aggregate = round2( sum w_c * 10 * mean_c / max_c / sum w_c ) over criteria that have a mean. */
  static Outcome aggregate(
      ReviewRound r,
      List<Member> members,
      List<Criterion> items,
      List<ReviewForm> forms,
      List<ReviewDetail> details) {
    var coverage = coverage(members, forms);
    var results = new ArrayList<ReviewResult>();
    var parts = new ArrayList<CriterionResult>();
    for (var m : members) {
      var received =
          forms.stream()
              .filter(f -> m.id().equals(f.recipientId))
              .map(f -> f.id)
              .collect(Collectors.toSet());
      var result = new ReviewResult();
      result.roundId = r.id;
      result.memberId = m.id();
      result.receivedCount = received.size();
      result.expectedReviewCount =
          (int) coverage.expected().stream().filter(p -> p.recipient().equals(m.id())).count();
      double weighted = 0, weights = 0;
      for (var c : items) {
        var scores =
            details.stream()
                .filter(d -> received.contains(d.formId) && d.criterionId.equals(c.id))
                .map(d -> d.score)
                .toList();
        var part = new CriterionResult();
        part.resultId = result.id;
        part.criterionId = c.id;
        part.validReviewCount = scores.size();
        part.aggregateScore = mean(scores);
        parts.add(part);
        if (part.aggregateScore != null) {
          weighted += c.weight * (10 * part.aggregateScore / c.maxScore);
          weights += c.weight;
        }
      }
      result.aggregateScore = weights == 0 ? null : Rules.round(weighted / weights);
      results.add(result);
    }
    return new Outcome(results, parts);
  }
}
