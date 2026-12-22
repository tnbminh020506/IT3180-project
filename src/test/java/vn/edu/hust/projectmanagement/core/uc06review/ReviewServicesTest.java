package vn.edu.hust.projectmanagement.core.uc06review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.hust.projectmanagement.core.uc06review.ReviewSubmissionService.Input;
import vn.edu.hust.projectmanagement.core.uc06review.RoundService.Item;
import vn.edu.hust.projectmanagement.core.uc06review.RoundService.Window;

class ReviewServicesTest {
  Fakes.Access access;
  Fakes.Repo repo;
  RoundService rounds;
  ReviewSubmissionService submissions;
  ReviewQueryService query;

  @BeforeEach
  void setUp() {
    access = new Fakes.Access().join("an", "mA").join("binh", "mB").join("mai", "mC");
    repo = new Fakes.Repo();
    rounds = new RoundService(repo, access);
    submissions = new ReviewSubmissionService(repo, access);
    query = new ReviewQueryService(repo, access);
  }

  static void status(HttpStatus expected, Runnable action) {
    var e = assertThrows(ResponseStatusException.class, action::run);
    assertEquals(expected, e.getStatusCode());
  }

  ReviewRound open(Item... items) {
    access.as("gv");
    return rounds.open(
        "p", new Window(Instant.now().minusSeconds(5), Instant.now().plusSeconds(600), List.of(items)));
  }

  String criterion(ReviewRound r, String name) {
    return repo.criteria(r.id).stream().filter(c -> c.name.equals(name)).findFirst().orElseThrow().id;
  }

  void send(String user, ReviewRound r, String recipient, Map<String, Double> scores) {
    access.as(user);
    submissions.submit(r.id, List.of(new Input(recipient, scores, "ok")));
  }

  void endWindow(ReviewRound r) {
    r.closedAt = Instant.now().minusMillis(1); // what the old test did with an SQL update
  }

  @Test
  void openValidatesInstructorWindowAndCriteria() {
    var now = Instant.now();
    access.as("an");
    status(HttpStatus.FORBIDDEN, () -> rounds.open("p", new Window(now, now.plusSeconds(60), List.of(new Item("a", true, 10, null)))));
    access.as("gv");
    status(HttpStatus.CONFLICT, () -> rounds.open("p", new Window(now, now, List.of(new Item("a", true, 10, null)))));
    status(HttpStatus.CONFLICT, () -> rounds.open("p", new Window(now.minusSeconds(9), now.minusSeconds(1), List.of(new Item("a", true, 10, null)))));
    status(HttpStatus.CONFLICT, () -> open());
    status(HttpStatus.CONFLICT, () -> open(new Item("A", true, 10, null), new Item(" a ", false, 5, null)));
    status(HttpStatus.CONFLICT, () -> open(new Item("a", true, 0, null)));
    status(HttpStatus.CONFLICT, () -> open(new Item("a", true, 10, 0.0)));
    access.active = false;
    status(HttpStatus.CONFLICT, () -> open(new Item("a", true, 10, null)));
    access.active = true;
    var r = open(new Item("effort", true, 10, null));
    assertEquals("OPEN", r.status);
    assertEquals(1.0, repo.criteria(r.id).getFirst().weight);
  }

  @Test
  void everyInvalidFormIsRejected() {
    var r = open(new Item("q", true, 5, null), new Item("p", false, 10, 2.0));
    var q = criterion(r, "q");
    var p = criterion(r, "p");
    status(HttpStatus.CONFLICT, () -> send("an", r, "mB", Map.of(p, 5.0))); // missing required
    status(HttpStatus.CONFLICT, () -> send("an", r, "mB", Map.of(q, 6.0))); // above max
    status(HttpStatus.CONFLICT, () -> send("an", r, "mB", Map.of(q, -1.0))); // negative
    status(HttpStatus.CONFLICT, () -> send("an", r, "mB", Map.of(q, 3.0, "x", 1.0))); // unknown criterion
    status(HttpStatus.CONFLICT, () -> send("an", r, "mB", Map.of())); // empty
    status(HttpStatus.FORBIDDEN, () -> send("an", r, "mA", Map.of(q, 3.0))); // self review
    status(HttpStatus.FORBIDDEN, () -> send("an", r, "mZ", Map.of(q, 3.0))); // not in team
    status(HttpStatus.FORBIDDEN, () -> send("outsider", r, "mB", Map.of(q, 3.0)));
    send("an", r, "mB", Map.of(q, 3.0));
    status(HttpStatus.CONFLICT, () -> send("an", r, "mB", Map.of(q, 4.0))); // one form per pair
    status(HttpStatus.CONFLICT, () -> submissions.submit(r.id, List.of()));
    endWindow(r);
    status(HttpStatus.CONFLICT, () -> send("binh", r, "mA", Map.of(q, 3.0))); // after deadline
    assertEquals(1, repo.forms.size());
  }

  @Test
  void senderRevisesOwnFormInsideTheWindow() {
    var r = open(new Item("effort", true, 10, null));
    var e = criterion(r, "effort");
    access.as("an");
    status(HttpStatus.CONFLICT, () -> submissions.updateReview(r.id, new Input("mB", Map.of(e, 7.0), null)));
    send("an", r, "mB", Map.of(e, 8.0));
    submissions.updateReview(r.id, new Input("mB", Map.of(e, 9.0), "sửa"));
    assertEquals(9.0, repo.details.getFirst().score);
    assertEquals(1, repo.details.size());
    status(HttpStatus.CONFLICT, () -> submissions.updateReview(r.id, new Input("mB", Map.of(e, 11.0), null)));
    endWindow(r);
    status(HttpStatus.CONFLICT, () -> submissions.updateReview(r.id, new Input("mB", Map.of(e, 7.0), null)));
  }

  @Test
  void myFormShowsTeammatesAndOnlyOwnScores() {
    var r = open(new Item("effort", true, 10, null));
    var e = criterion(r, "effort");
    send("an", r, "mB", Map.of(e, 8.0));
    send("binh", r, "mA", Map.of(e, 6.0));
    access.as("an");
    var form = query.myForm(r.id);
    assertEquals(List.of("mB", "mC"), form.recipients().stream().map(m -> m.id()).toList());
    assertEquals(1, form.submitted().size());
    assertEquals(8.0, form.details().getFirst().score);
    status(HttpStatus.FORBIDDEN, () -> query.view(r.id)); // students never see the results page
    access.as("outsider");
    status(HttpStatus.FORBIDDEN, () -> query.myForm(r.id));
  }

  @Test
  void lifecycleMatchesTheOldWorkflowTest() {
    access.team.removeIf(m -> m.id().equals("mC")); // two-member team as in PostgresWorkflowTest
    var r = open(new Item("effort", true, 10, null));
    var e = criterion(r, "effort");
    send("an", r, "mB", Map.of(e, 8.0));
    send("binh", r, "mA", Map.of(e, 6.0));
    access.as("gv");
    status(HttpStatus.CONFLICT, () -> rounds.aggregate(r.id)); // window still open
    status(HttpStatus.CONFLICT, () -> rounds.confirm(r.id)); // not aggregated
    rounds.close(r.id);
    var results = rounds.aggregate(r.id);
    assertEquals(List.of(6.0, 8.0), results.stream().map(x -> x.aggregateScore).toList());
    status(HttpStatus.CONFLICT, () -> rounds.aggregate(r.id)); // aggregate once
    var view = query.view(r.id);
    assertTrue(((java.util.Set<?>) view.get("missing")).isEmpty());
    rounds.confirm(r.id);
    rounds.confirm(r.id); // idempotent
    assertEquals(2, repo.finals.size());
    assertEquals(2, query.readFinal("p", Instant.now()).size());
    assertTrue(query.readFinal("p", Instant.now().minusSeconds(60)).isEmpty());

    var other = open(new Item("effort", true, 10, null));
    endWindow(other);
    var none = rounds.aggregate(other.id);
    assertNull(none.getFirst().aggregateScore); // no review is null, never 0
    status(HttpStatus.CONFLICT, () -> rounds.confirm(other.id)); // one confirmed result per member
    assertEquals("AGGREGATED", other.status);
    assertEquals(2, repo.finals.size());
  }

  @Test
  void missingReviewsAreCountedNotScored() {
    var r = open(new Item("effort", true, 10, null));
    var e = criterion(r, "effort");
    send("an", r, "mB", Map.of(e, 10.0));
    send("mai", r, "mB", Map.of(e, 6.0));
    access.as("gv");
    endWindow(r);
    var byMember = rounds.aggregate(r.id).stream().collect(java.util.stream.Collectors.toMap(x -> x.memberId, x -> x));
    assertEquals(8.0, byMember.get("mB").aggregateScore);
    assertEquals(2, byMember.get("mB").receivedCount);
    assertEquals(2, byMember.get("mB").expectedReviewCount);
    assertNull(byMember.get("mA").aggregateScore);
    assertTrue(byMember.get("mA").hasMissingReviews());
    assertEquals(4, ((java.util.Set<?>) query.view(r.id).get("missing")).size()); // 6 expected - 2 sent
  }

  @Test
  void onlyInstructorRunsTheRound() {
    var r = open(new Item("effort", true, 10, null));
    access.as("an");
    status(HttpStatus.FORBIDDEN, () -> rounds.close(r.id));
    status(HttpStatus.FORBIDDEN, () -> rounds.aggregate(r.id));
    status(HttpStatus.FORBIDDEN, () -> rounds.confirm(r.id));
    assertEquals(1, query.list("p").size());
    access.as("outsider");
    status(HttpStatus.FORBIDDEN, () -> query.list("p"));
  }
}
