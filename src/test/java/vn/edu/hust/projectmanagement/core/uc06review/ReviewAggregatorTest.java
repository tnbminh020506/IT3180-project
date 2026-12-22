package vn.edu.hust.projectmanagement.core.uc06review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import vn.edu.hust.projectmanagement.core.uc06review.IProjectAccessReader.Member;

/** The formula and invariants of plan section 3.3 / 4, on fixed examples and random rounds. */
class ReviewAggregatorTest {
  record Round(ReviewRound round, List<Member> members, List<Criterion> criteria, List<ReviewForm> forms, List<ReviewDetail> details) {
    ReviewAggregator.Outcome run() {
      return ReviewAggregator.aggregate(round, members, criteria, forms, details);
    }

    List<Double> scores() {
      return run().results().stream().map(r -> r.aggregateScore).toList();
    }
  }

  static Criterion criterion(String id, double max, double weight) {
    var c = new Criterion();
    c.id = id;
    c.maxScore = max;
    c.weight = weight;
    c.required = true;
    return c;
  }

  static void form(Round r, String sender, String recipient, Object... scores) {
    var f = new ReviewForm();
    f.senderId = sender;
    f.recipientId = recipient;
    r.forms().add(f);
    for (int i = 0; i < scores.length; i += 2) {
      var d = new ReviewDetail();
      d.formId = f.id;
      d.criterionId = (String) scores[i];
      d.score = (double) scores[i + 1];
      r.details().add(d);
    }
  }

  static Round round(List<String> members, Criterion... criteria) {
    return new Round(
        new ReviewRound(),
        members.stream().map(m -> new Member(m, m, m)).toList(),
        List.of(criteria),
        new ArrayList<>(),
        new ArrayList<>());
  }

  @Test
  void liveTestExampleGivesNine() {
    var r = round(List.of("an", "mai"), criterion("q", 5, 3), criterion("p", 5, 1));
    form(r, "an", "mai", "q", 5.0, "p", 3.0);
    form(r, "mai", "an", "q", 5.0, "p", 3.0);
    assertEquals(List.of(9.0, 9.0), r.scores()); // (3*10 + 1*6) / 4
  }

  @Test
  void sortedMeanIsIndependentOfRowOrder() {
    var xs = List.of(2.27, 8.86, 0.34, 7.15); // exact mean 4.655
    var ys = List.of(7.15, 8.86, 0.34, 2.27);
    // old CourseAggregationPolicy: round(average()) depends on row order at a .xx5 boundary
    assertNotEquals(
        Rules.round(xs.stream().mapToDouble(Double::doubleValue).average().orElseThrow()),
        Rules.round(ys.stream().mapToDouble(Double::doubleValue).average().orElseThrow()));
    assertEquals(ReviewAggregator.mean(xs), ReviewAggregator.mean(ys));
    assertNull(ReviewAggregator.mean(List.of()));
  }

  @Test
  void randomRoundsKeepBoundsScalingAndOrderInvariance() {
    var rnd = new Random(20261222);
    double[] maxes = {5, 10, 4.5, 100};
    double[] weights = {1, 2, 0.5, 3};
    for (int run = 0; run < 2000; run++) {
      var names = new ArrayList<String>();
      for (int i = 2 + rnd.nextInt(5); i > 0; i--) names.add("m" + i);
      var criteria = new ArrayList<Criterion>();
      for (int i = 1 + rnd.nextInt(4); i > 0; i--)
        criteria.add(criterion("c" + i, maxes[rnd.nextInt(4)], weights[rnd.nextInt(4)]));
      var r = round(names, criteria.toArray(Criterion[]::new));
      var full = round(names, criteria.toArray(Criterion[]::new));
      var heavy = round(names, criteria.stream().map(c -> criterion(c.id, c.maxScore, c.weight * 3)).toArray(Criterion[]::new));
      int sent = 0;
      for (var a : names)
        for (var b : names) {
          if (a.equals(b) || rnd.nextDouble() < 0.3) continue;
          var args = new ArrayList<Object>();
          var maxArgs = new ArrayList<Object>();
          for (var c : criteria) {
            if (rnd.nextDouble() < 0.3 && !args.isEmpty()) continue;
            args.add(c.id);
            args.add(Rules.round(rnd.nextDouble() * c.maxScore));
            maxArgs.add(c.id);
            maxArgs.add(c.maxScore);
          }
          form(r, a, b, args.toArray());
          form(heavy, a, b, args.toArray());
          form(full, a, b, maxArgs.toArray());
          sent++;
        }
      var out = r.run();
      int n = names.size();
      assertEquals(n * (n - 1), ReviewAggregator.coverage(r.members(), r.forms()).expected().size());
      assertEquals(n * (n - 1) - sent, ReviewAggregator.coverage(r.members(), r.forms()).missing().size());
      assertEquals(sent, out.results().stream().mapToInt(x -> x.receivedCount).sum());
      for (var x : out.results()) {
        assertEquals(n - 1, x.expectedReviewCount);
        if (x.receivedCount == 0) assertNull(x.aggregateScore);
        else assertTrue(x.aggregateScore >= 0 && x.aggregateScore <= 10);
      }
      for (var x : full.run().results()) if (x.receivedCount > 0) assertEquals(10.0, x.aggregateScore);
      var base = r.scores();
      var scaled = heavy.scores();
      for (int i = 0; i < base.size(); i++)
        if (base.get(i) != null) assertTrue(Math.abs(base.get(i) - scaled.get(i)) <= 0.01 + 1e-9);
      Collections.shuffle(r.forms(), rnd);
      Collections.shuffle(r.details(), rnd);
      assertEquals(base, r.scores());
    }
  }
}
