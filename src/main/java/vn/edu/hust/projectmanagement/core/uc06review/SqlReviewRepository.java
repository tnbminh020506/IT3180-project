package vn.edu.hust.projectmanagement.core.uc06review;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;

@Repository
public class SqlReviewRepository implements IReviewRepository {
  @PersistenceContext private EntityManager em;

  private <T> List<T> list(Class<T> type, String jpql, Object... args) {
    var q = em.createQuery(jpql, type);
    for (int i = 0; i < args.length; i++) q.setParameter(i + 1, args[i]);
    return q.getResultList();
  }

  public ReviewRound round(String id) {
    return Rules.found(em.find(ReviewRound.class, id));
  }

  public ReviewRound lockRound(String id) {
    return Rules.found(em.find(ReviewRound.class, id, LockModeType.PESSIMISTIC_WRITE));
  }

  public List<ReviewRound> rounds(String project) {
    return list(ReviewRound.class, "from RowReviewRound where projectId=?1 order by openedAt", project);
  }

  public void addRound(ReviewRound r, List<Criterion> criteria) {
    em.persist(r);
    criteria.forEach(em::persist);
  }

  public List<Criterion> criteria(String round) {
    return list(Criterion.class, "from RowCriterion where roundId=?1 order by name", round);
  }

  public ReviewForm form(String round, String sender, String recipient) {
    return list(
            ReviewForm.class,
            "from RowReviewForm where roundId=?1 and senderId=?2 and recipientId=?3",
            round,
            sender,
            recipient)
        .stream()
        .findFirst()
        .orElse(null);
  }

  public List<ReviewForm> forms(String round) {
    return list(ReviewForm.class, "from RowReviewForm where roundId=?1", round);
  }

  public void saveForm(ReviewForm f, Map<String, Double> scores) {
    if (!em.contains(f)) em.persist(f);
    list(ReviewDetail.class, "from RowReviewDetail where formId=?1", f.id).forEach(em::remove);
    em.flush(); // unique (form_id, criterion_id): delete before insert
    scores.forEach(
        (criterion, score) -> {
          var d = new ReviewDetail();
          d.formId = f.id;
          d.criterionId = criterion;
          d.score = score;
          em.persist(d);
        });
  }

  public List<ReviewDetail> details(String round, String sender) {
    return sender == null
        ? list(
            ReviewDetail.class,
            "from RowReviewDetail where formId in (select f.id from RowReviewForm f where f.roundId=?1)",
            round)
        : list(
            ReviewDetail.class,
            "from RowReviewDetail where formId in (select f.id from RowReviewForm f where f.roundId=?1"
                + " and f.senderId=?2)",
            round,
            sender);
  }

  public void saveResults(List<ReviewResult> results, List<CriterionResult> parts) {
    results.forEach(em::persist);
    parts.forEach(em::persist);
  }

  public List<ReviewResult> results(String round) {
    return list(ReviewResult.class, "from RowReviewResult where roundId=?1 order by memberId", round);
  }

  public List<CriterionResult> criterionResults(String round) {
    return list(
        CriterionResult.class,
        "from RowCriterionResult where resultId in (select r.id from RowReviewResult r where"
            + " r.roundId=?1)",
        round);
  }

  public FinalReview finalOf(String project, String member) {
    return em.find(FinalReview.class, new FinalReview.Key(project, member));
  }

  public void addFinal(FinalReview f) {
    em.persist(f);
  }

  public List<ReviewResult> finals(String project, Instant at) {
    return list(
        ReviewResult.class,
        "from RowReviewResult where id in (select f.resultId from RowFinalReview f where"
            + " f.projectId=?1 and f.confirmedAt<=?2) order by memberId",
        project,
        at);
  }
}
