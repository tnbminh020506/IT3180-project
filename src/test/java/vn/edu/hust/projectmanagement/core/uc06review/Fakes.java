package vn.edu.hust.projectmanagement.core.uc06review;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import vn.edu.hust.projectmanagement.core.uc06review.IProjectAccessReader.Member;

/** In-memory stand-ins for core/shared, UC02 and the database, following the port contracts. */
final class Fakes {
  private Fakes() {}

  static final class Access implements IProjectAccessReader {
    String user;
    final Map<String, String> memberByUser = new HashMap<>();
    final List<Member> team = new ArrayList<>();
    String instructor = "gv";
    boolean active = true;

    Access join(String user, String member) {
      memberByUser.put(user, member);
      team.add(new Member(member, user, user));
      return this;
    }

    Access as(String u) {
      user = u;
      return this;
    }

    public String member(String project) {
      return memberByUser.get(user);
    }

    public boolean isInstructor(String project) {
      return instructor.equals(user);
    }

    public boolean isActive(String project) {
      return active;
    }

    public List<Member> members(String project) {
      return team;
    }
  }

  static final class Repo implements IReviewRepository {
    final Map<String, ReviewRound> rounds = new HashMap<>();
    final List<Criterion> criteria = new ArrayList<>();
    final List<ReviewForm> forms = new ArrayList<>();
    final List<ReviewDetail> details = new ArrayList<>();
    final List<ReviewResult> results = new ArrayList<>();
    final List<CriterionResult> parts = new ArrayList<>();
    final Map<String, FinalReview> finals = new HashMap<>();

    public ReviewRound round(String id) {
      return Rules.found(rounds.get(id));
    }

    public ReviewRound lockRound(String id) {
      return round(id);
    }

    public List<ReviewRound> rounds(String p) {
      return rounds.values().stream().filter(r -> r.projectId.equals(p)).toList();
    }

    public void addRound(ReviewRound r, List<Criterion> items) {
      rounds.put(r.id, r);
      criteria.addAll(items);
    }

    public List<Criterion> criteria(String round) {
      return criteria.stream().filter(c -> c.roundId.equals(round)).toList();
    }

    public ReviewForm form(String round, String sender, String recipient) {
      return forms.stream()
          .filter(f -> f.roundId.equals(round) && f.senderId.equals(sender) && f.recipientId.equals(recipient))
          .findFirst()
          .orElse(null);
    }

    public List<ReviewForm> forms(String round) {
      return forms.stream().filter(f -> f.roundId.equals(round)).toList();
    }

    public void saveForm(ReviewForm f, Map<String, Double> scores) {
      if (!forms.contains(f)) forms.add(f);
      details.removeIf(d -> d.formId.equals(f.id));
      scores.forEach(
          (c, s) -> {
            var d = new ReviewDetail();
            d.formId = f.id;
            d.criterionId = c;
            d.score = s;
            details.add(d);
          });
    }

    public List<ReviewDetail> details(String round, String sender) {
      var ids = forms(round).stream().filter(f -> sender == null || f.senderId.equals(sender)).map(f -> f.id).toList();
      return details.stream().filter(d -> ids.contains(d.formId)).toList();
    }

    public void saveResults(List<ReviewResult> rs, List<CriterionResult> ps) {
      results.addAll(rs);
      parts.addAll(ps);
    }

    public List<ReviewResult> results(String round) {
      return results.stream().filter(r -> r.roundId.equals(round)).toList();
    }

    public List<CriterionResult> criterionResults(String round) {
      var ids = results(round).stream().map(r -> r.id).toList();
      return parts.stream().filter(p -> ids.contains(p.resultId)).toList();
    }

    public FinalReview finalOf(String project, String member) {
      return finals.get(project + "/" + member);
    }

    public void addFinal(FinalReview f) {
      Rules.check(finals.putIfAbsent(f.projectId + "/" + f.memberId, f) == null, "pk");
    }

    public List<ReviewResult> finals(String project, Instant at) {
      return finals.values().stream()
          .filter(f -> f.projectId.equals(project) && !f.confirmedAt.isAfter(at))
          .map(f -> results.stream().filter(r -> r.id.equals(f.resultId)).findFirst().orElseThrow())
          .toList();
    }
  }
}
