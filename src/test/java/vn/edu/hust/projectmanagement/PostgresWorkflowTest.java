package vn.edu.hust.projectmanagement;

import static org.junit.jupiter.api.Assertions.*;

import java.net.*;
import java.net.http.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "TEAMMATCH_IT", matches = "true")
@org.springframework.test.annotation.DirtiesContext(
    classMode = org.springframework.test.annotation.DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PostgresWorkflowTest {
  @org.springframework.test.context.DynamicPropertySource
  static void schema(org.springframework.test.context.DynamicPropertyRegistry props) {
    var schema = "it_" + UUID.randomUUID().toString().replace("-", "");
    props.add("spring.flyway.schemas", () -> schema);
    props.add("spring.datasource.hikari.schema", () -> schema);
  }

  @LocalServerPort int port;
  @Autowired JdbcTemplate db;
  final ObjectMapper mapper = new ObjectMapper();
  final HttpClient http = HttpClient.newHttpClient();
  final Map<String, String> tokens = new HashMap<>();

  JsonNode call(String who, String method, String route, Object payload, int expected)
      throws Exception {
    var request =
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/" + route))
            .header("Authorization", "Bearer " + tokens.get(who))
            .header("Content-Type", "application/json")
            .method(
                method,
                payload == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)))
            .build();
    var response = http.send(request, HttpResponse.BodyHandlers.ofString());
    assertEquals(expected, response.statusCode(), route + " " + response.body());
    return response.body().isBlank() ? null : mapper.readTree(response.body());
  }

  JsonNode post(String user, String path, Object body) throws Exception {
    return call(user, "POST", path, body, 200);
  }

  JsonNode get(String user, String path) throws Exception {
    return call(user, "GET", path, null, 200);
  }

  @BeforeEach
  void setup() {
    assertEquals("teammatch_test", db.queryForObject("select current_database()", String.class));
    assertEquals("true", System.getenv("TEAMMATCH_IT"));
    for (String u : List.of("manager", "teacher", "a", "b", "c", "d")) {
      db.update("insert into tm_user values(?,?,?)", u, u, u + "@example.org");
      tokens.put(u, UUID.randomUUID().toString());
      db.update(
          "insert into tm_access_token values(encode(sha256(convert_to(?, 'UTF8')),"
              + " 'hex'),?,now()+interval '1 hour')",
          tokens.get(u),
          u);
    }
    db.update("insert into tm_course values('se','Software','manager','teacher','{}','SE')");
    for (String s : List.of("a", "b", "c", "d")) {
      db.update("insert into tm_student values(?,?,'CS')", s, s);
      db.update("insert into tm_enrollment values(?,'se',?)", s, s);
      db.update("insert into tm_grade_source values(?,'CS','1',8,3)", s);
    }
  }

  @Test
  void workflow() throws Exception {
    post("manager", "courses/se/profiles", null);
    post("manager", "courses/se/profiles", null);
    for (String s : List.of("a", "b", "c", "d"))
      call(s, "PUT", "profile", Map.of("skills", List.of("Java")), 200);
    var window = window();
    String round = post("manager", "courses/se/rounds", window).get("id").asString();
    String topicRound =
        post("teacher", "rounds/" + round + "/topic-rounds", window).get("id").asString();
    String topic =
        post(
                "teacher",
                "topic-rounds/" + topicRound + "/topics",
                Map.of("name", "Web", "requirements", "REST", "limit", 2))
            .get("id")
            .asString();
    for (String s : List.of("a", "b"))
      post(s, "rounds/" + round + "/registration", Map.of("role", "DEV", "topicId", topic));
    String plan = post("manager", "rounds/" + round + "/plans", null).get("id").asString();
    var alloc = get("manager", "plans/" + plan).get("allocations");
    String team = alloc.get(0).get("proposedTeam").asString();
    var teams = post("manager", "plans/" + plan + "/finalize?version=0", Map.of(team, "a"));
    String app = teams.get(0).get("applicationId").asString();
    post("b", "applications/" + app + "/choice", Map.of("topicId", topic));
    call("a", "POST", "applications/" + app + "/choice", Map.of("topicId", topic), 409);
    String p = post("teacher", "applications/" + app + "/finalize", null).get("id").asString();
    assertEquals(
        p, post("teacher", "applications/" + app + "/finalize", null).get("id").asString());
    String root = "projects/" + p;
    var members = get("a", root + "/members");
    String ma =
        members.get(0).get("studentId").asString().equals("a")
            ? members.get(0).get("id").asString()
            : members.get(1).get("id").asString();
    String mb =
        members.get(0).get("studentId").asString().equals("b")
            ? members.get(0).get("id").asString()
            : members.get(1).get("id").asString();
    var info =
        Map.of(
            "title",
            "API",
            "week",
            1,
            "position",
            "DEV",
            "deadline",
            Instant.now().plusSeconds(3600).toString());
    String task = post("a", root + "/tasks", info).get("id").asString();
    String path = "tasks/" + task;
    post("b", path + "/claim?version=0", null);
    call("a", "POST", path + "/claim?version=0", null, 409);
    post(
        "b",
        path + "/reports",
        Map.of("content", "done", "hash", "abcdef1", "message", "fix " + task));
    call("a", "DELETE", path + "?version=1", null, 409);
    var update =
        post("b", path + "/updates?version=1", Map.of("status", "DONE", "percentage", 100));
    String approve =
        path + "/approve?version=2&updateId=" + update.get("update").get("id").asString();
    call("b", "POST", approve, null, 403);
    post("a", approve, null);
    assertEquals(1, get("teacher", root + "/progress").get("summary").get("completed").asInt());
    String rr =
        post(
                "teacher",
                root + "/reviews",
                Map.of(
                    "from",
                    Instant.now().minusSeconds(5).toString(),
                    "until",
                    Instant.now().plusSeconds(600).toString(),
                    "criteria",
                    List.of(Map.of("name", "effort", "required", true, "maxScore", 10))))
            .get("id")
            .asString();
    String review = "reviews/" + rr;
    String item = get("a", review + "/form").get("criteria").get(0).get("id").asString();
    call("a", "GET", review, null, 403);
    var row = Map.of("recipient", mb, "scores", Map.of(item, 8));
    post("a", review + "/form", List.of(row));
    call("a", "POST", review + "/form", List.of(row), 409);
    call("a", "PUT", review + "/form", Map.of("recipient", mb, "scores", Map.of(item, 11)), 409);
    post("b", review + "/form", List.of(Map.of("recipient", ma, "scores", Map.of(item, 6))));
    db.update("update tm_review_round set closed_at=now() where id=?", rr);
    call("a", "PUT", review + "/form", row, 409);
    post("teacher", review + "/aggregate", null);
    call("teacher", "POST", root + "/finish", null, 409);
    post("teacher", review + "/confirm", null);
    post("teacher", review + "/confirm", null);
    String otherRound =
        post(
                "teacher",
                root + "/reviews",
                Map.of(
                    "from",
                    Instant.now().minusSeconds(5).toString(),
                    "until",
                    Instant.now().plusSeconds(600).toString(),
                    "criteria",
                    List.of(Map.of("name", "effort", "required", true, "maxScore", 10))))
            .get("id")
            .asString();
    db.update("update tm_review_round set closed_at=now() where id=?", otherRound);
    var noScores = post("teacher", "reviews/" + otherRound + "/aggregate", null);
    assertTrue(noScores.get(0).get("aggregateScore").isNull());
    call("teacher", "POST", "reviews/" + otherRound + "/confirm", null, 409);
    assertEquals(
        "AGGREGATED",
        db.queryForObject(
            "select status from tm_review_round where id=?", String.class, otherRound));
    assertEquals(2, db.queryForObject("select count(*) from tm_final_review", Integer.class));
    String report = "final-reports/" + post("teacher", root + "/finish", null).get("id").asString();
    call("b", "GET", report + "/mine", null, 403);
    call("a", "GET", report, null, 403);
    post("teacher", report + "/publish?version=0", null);
    var mine = get("b", report + "/mine");
    assertEquals(9.0, mine.get("grade").get("totalScore").asDouble());
    String component =
        db.queryForObject(
            "select c.id from tm_grade_component c join tm_individual_grade g on"
                + " g.id=c.individual_grade_id where g.member_id=?",
            String.class,
            mb);
    String appeal = post("b", report + "/appeals", "review").get("id").asString();
    post(
        "teacher",
        "appeals/" + appeal + "/resolve",
        Map.of(
            "result",
            "accepted",
            "change",
            Map.of("component", component, "score", 9, "version", 1, "reason", "correction")));
    assertEquals(9.5, get("b", report + "/mine").get("grade").get("totalScore").asDouble());
    assertEquals(1, get("teacher", report).get("changes").size());
    for (String format : List.of("pdf", "xlsx")) {
      var req =
          HttpRequest.newBuilder(
                  URI.create(
                      "http://127.0.0.1:" + port + "/api/" + report + "/export?format=" + format))
              .header("Authorization", "Bearer " + tokens.get("teacher"))
              .build();
      var bytes = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
      assertEquals(200, bytes.statusCode());
      assertTrue(bytes.body().length > 300);
    }
  }

  Map<String, Object> window() {
    return Map.of(
        "from",
        Instant.now().minusSeconds(60).toString(),
        "until",
        Instant.now().plusSeconds(7200).toString(),
        "size",
        2,
        "allowProposals",
        true);
  }

  private void race(String path, Object data) throws Exception {
    var gate = new CyclicBarrier(2);
    try (var pool = Executors.newFixedThreadPool(2)) {
      List<Future<Integer>> responses = new ArrayList<>();
      for (String actor : List.of("a", "b"))
        responses.add(
            pool.submit(
                () -> {
                  var req =
                      HttpRequest.newBuilder(
                              URI.create("http://127.0.0.1:" + port + "/api/" + path))
                          .timeout(Duration.ofSeconds(15))
                          .header("Content-Type", "application/json")
                          .header("Authorization", "Bearer " + tokens.get(actor))
                          .POST(
                              HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(data)))
                          .build();
                  gate.await(5, TimeUnit.SECONDS);
                  return http.send(req, HttpResponse.BodyHandlers.ofString()).statusCode();
                }));
      var codes = new ArrayList<Integer>();
      for (var response : responses) codes.add(response.get());
      Collections.sort(codes);
      assertEquals(List.of(200, 409), codes);
    }
  }

  @Test
  void concurrentClaimsAndTopicFirst() throws Exception {
    post("manager", "courses/se/profiles", null);
    for (String s : List.of("a", "b", "c", "d"))
      call(s, "PUT", "profile", Map.of("skills", List.of("Java")), 200);
    var window = window();
    String r = post("manager", "courses/se/rounds", window).get("id").asString();
    String tr = post("teacher", "rounds/" + r + "/topic-rounds", window).get("id").asString();
    String topic =
        post(
                "teacher",
                "topic-rounds/" + tr + "/topics",
                Map.of("name", "Web", "requirements", "Demo", "limit", 1))
            .get("id")
            .asString();
    var choice = Map.of("topicId", topic);
    for (String s : List.of("a", "b"))
      post(s, "rounds/" + r + "/registration", Map.of("role", "DEV", "topicId", topic));
    var application =
        post(
            "c",
            "rounds/" + r + "/applications",
            Map.of(
                "roles",
                Map.of("c", "DEV", "d", "TEST"),
                "choice",
                Map.of("proposal", "Database")));
    var prop = application.get("choice").get("id").asString();
    String existing = application.get("application").get("id").asString();
    post("teacher", "proposals/" + prop + "/feedback?decision=REJECTED", "clarify");
    call("c", "PUT", "proposals/" + prop, "database backend", 200);
    post("teacher", "proposals/" + prop + "/feedback?decision=APPROVED", "ok");
    post("teacher", "applications/" + existing + "/finalize", null);
    assertEquals(0, db.queryForObject("select count(*) from tm_project", Integer.class));
    String plan = post("manager", "rounds/" + r + "/plans", null).get("id").asString();
    var rows = get("manager", "plans/" + plan).get("allocations");
    String newName =
        rows.valueStream()
            .map(x -> x.get("proposedTeam").asString())
            .filter(x -> !x.equals(existing))
            .findFirst()
            .orElseThrow();
    var teams =
        post(
            "manager",
            "plans/" + plan + "/finalize?version=0",
            Map.of(existing, "c", newName, "a"));
    assertEquals(1, db.queryForObject("select count(*) from tm_project", Integer.class));
    String app =
        teams
            .valueStream()
            .map(t -> t.get("applicationId").asString())
            .filter(x -> !x.equals(existing))
            .findFirst()
            .orElseThrow();
    race("applications/" + app + "/choice", choice);
    String p = post("teacher", "applications/" + app + "/finalize", null).get("id").asString();
    String other = db.queryForObject("select id from tm_project where id<>?", String.class, p);
    call("teacher", "PUT", "projects/" + other + "/topic?topic=" + topic, null, 409);
    assertEquals(
        2, db.queryForObject("select count(distinct topic_id) from tm_project", Integer.class));
    var info =
        Map.of(
            "title",
            "API",
            "week",
            1,
            "position",
            "DEV",
            "deadline",
            Instant.now().plusSeconds(3600).toString());
    String task = post("a", "projects/" + p + "/tasks", info).get("id").asString();
    race("tasks/" + task + "/claim?version=0", Map.of());
    assertEquals(1, db.queryForObject("select count(*) from tm_task_assignment", Integer.class));
    var member = get("a", "projects/" + p + "/members").get(0);
    String assigned = member.get("studentId").asString();
    String t = "tasks/" + post("a", "projects/" + p + "/tasks", info).get("id").asString();
    post("a", t + "/assign?version=0&member=" + member.get("id").asString(), null);
    call(assigned.equals("a") ? "b" : "a", "POST", t + "/accept?version=1", null, 403);
    post(assigned, t + "/accept?version=1", null);
    String rid =
        post(
                assigned,
                t + "/reports",
                Map.of("hash", "123abcd", "message", "fix " + t.substring(6), "content", "Done"))
            .get("id")
            .asString();
    call("teacher", "POST", "reports/" + rid + "/decision?approved=true", null, 403);
    post("a", "reports/" + rid + "/decision?approved=true", null);
    assertEquals(
        0, get("teacher", "projects/" + p + "/progress").get("summary").get("completed").asInt());
  }

  @Test
  void retainedApplicationAndCorrections() throws Exception {
    call("unknown", "GET", "courses", null, 401);
    call("a", "POST", "courses/se/profiles", null, 403);
    post("manager", "courses/se/profiles", null);
    for (String s : List.of("a", "b", "c", "d"))
      call(s, "PUT", "profile", Map.of("skills", List.of("Java")), 200);
    assertEquals(1, get("a", "courses").size());
    db.update("update tm_grade_source set score=9 where student_id='a'");
    post("a", "profile/sync", null);
    var profile = get("a", "profile");
    assertEquals(9, profile.get("grades").get(0).get("score").asDouble());
    assertEquals(1, profile.get("competencies").size());
    assertTrue(profile.get("profile").get("skills").isArray());
    String round = post("manager", "courses/se/rounds", window()).get("id").asString();
    String tr = post("teacher", "rounds/" + round + "/topic-rounds", window()).get("id").asString();
    String first =
        post(
                "teacher",
                "topic-rounds/" + tr + "/topics",
                Map.of("name", "Mobile", "requirements", "App", "limit", 1))
            .get("id")
            .asString();
    String next =
        post(
                "teacher",
                "topic-rounds/" + tr + "/topics",
                Map.of("name", "Backend", "requirements", "REST", "limit", 1))
            .get("id")
            .asString();
    String url = "rounds/" + round + "/applications";
    post(
        "a",
        url,
        Map.of("roles", Map.of("a", "DEV", "b", "TEST"), "choice", Map.of("topicId", first)));
    var second =
        post(
            "d",
            url,
            Map.of("roles", Map.of("d", "DEV", "c", "TEST"), "choice", Map.of("topicId", first)));
    assertEquals("FULL", second.get("choice").get("status").asString());
    assertEquals(2, get("teacher", url).size());
    String app = second.get("application").get("id").asString();
    call("b", "POST", "applications/" + app + "/choice", Map.of("topicId", next), 403);
    post("c", "applications/" + app + "/choice", Map.of("topicId", next));
    post("teacher", "applications/" + app + "/finalize", null);
    String plan = post("manager", "rounds/" + round + "/plans", null).get("id").asString();
    var details = get("manager", "plans/" + plan);
    var row = details.get("allocations").get(0);
    call(
        "manager",
        "PATCH",
        "plans/" + plan + "?version=0",
        Map.of(row.get("registrationId").asString(), row.get("proposedTeam").asString()),
        200);
    assertEquals(1, get("manager", "plans/" + plan).get("plan").get("version").asInt());
    call("manager", "POST", "plans/" + plan + "/finalize?version=0", Map.of(), 409);
    post(
        "manager",
        "plans/" + plan + "/finalize?version=1",
        Map.of(
            app,
            "d",
            get("teacher", url)
                .valueStream()
                .map(x -> x.get("application_id").asString())
                .filter(x -> !x.equals(app))
                .findFirst()
                .orElseThrow(),
            "a"));
    String p = db.queryForObject("select id from tm_project", String.class);
    String replacement =
        post(
                "teacher",
                "topic-rounds/" + tr + "/topics",
                Map.of("name", "Other", "requirements", "SQL", "limit", 1))
            .get("id")
            .asString();
    call("teacher", "PUT", "projects/" + p + "/topic?topic=" + replacement, null, 200);
    assertEquals(replacement, get("c", "projects/" + p).get("topicId").asString());
    assertEquals(
        replacement,
        db.queryForObject(
            "select topic_id from tm_topic_registration where application_id=?",
            String.class,
            app));
  }
}
