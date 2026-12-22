package vn.edu.hust.projectmanagement.core.uc02formation;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.ICourseAccessReader;
import vn.edu.hust.projectmanagement.core.shared.Identity;
import vn.edu.hust.projectmanagement.core.shared.Student;
import vn.edu.hust.projectmanagement.core.shared.User;
import vn.edu.hust.projectmanagement.core.uc01profile.CourseCompetency;
import vn.edu.hust.projectmanagement.core.uc01profile.StudentProfile;
import vn.edu.hust.projectmanagement.core.uc03topic.ITopicRepository;
import vn.edu.hust.projectmanagement.core.uc03topic.Topic;

@Profile("!demo")
@Service
@Transactional
public class TeamPlanningService {
  private final Db db;
  private final Identity actor;
  private final ICourseAccessReader access;
  private final ITeamRepository plans;
  private final IRegistrationRepository entries;
  private final TeamMatching matching;
  private final ITopicRepository topics;

  public TeamPlanningService(
      Db db,
      Identity actor,
      ICourseAccessReader access,
      ITeamRepository plans,
      IRegistrationRepository entries,
      TeamMatching matching,
      ITopicRepository topics) {
    this.db = db;
    this.actor = actor;
    this.access = access;
    this.plans = plans;
    this.entries = entries;
    this.matching = matching;
    this.topics = topics;
  }

  TeamFormationRound manage(String id) {
    var r = db.lock(TeamFormationRound.class, id);
    allow(access.isCourseManager(r.courseId, actor.user()));
    check(db.one(TeamPlan.class, "roundId=?1 and status='FINAL'", id) == null, "Đã chốt");
    return r;
  }

  public TeamFormationRound open(String course, Instant from, Instant until, int size) {
    allow(access.isCourseManager(course, actor.user()));
    check(need(from).isBefore(need(until)), "Sai hạn");
    var r = new TeamFormationRound();
    r.courseId = course;
    r.openedAt = from;
    r.closedAt = until;
    plans.saveCriteria(r, size);
    return db.add(r);
  }

  public void updateCriteria(String r, int size) {
    plans.saveCriteria(manage(r), size);
  }

  public boolean checkFeasibility(String r) {
    return manage(r).checkFeasibility(entries.findByRound(r).size());
  }

  private static final Pattern ALIAS_PATTERN = Pattern.compile("\\b(SV\\d+)\\b");

  public List<String> suggest(String r) {
    var round = manage(r);
    var regs = entries.findByRound(r);
    if (regs.isEmpty()) return List.of("Chưa có sinh viên nào đăng ký trong đợt này.");

    var input = new ArrayList<String>();
    input.add("ROUND_SIZE=" + round.size());
    var aliasToName = new LinkedHashMap<String, String>();
    var appAliases = new HashMap<String, String>();

    int idx = 1;
    for (var reg : regs) {
      String alias = "SV" + (idx++);
      var student = db.get(Student.class, reg.studentId);
      var user = db.get(User.class, student.userId);
      aliasToName.put(alias, user.fullName);

      var profile = db.one(StudentProfile.class, "studentId=?1", reg.studentId);
      String skills = profile == null || profile.skills == null ? "[]" : profile.skills;
      var comp = reg.competencyId == null ? null : db.em.find(CourseCompetency.class, reg.competencyId);
      String score = comp == null || comp.result == null ? "N/A" : comp.result;

      String topicId = reg.preferredTopicId;
      if (topicId == null && reg.applicationId != null) {
        var tr = topics.findRegistration(reg.applicationId);
        if (tr != null) topicId = tr.topicId;
      }
      String topicName = "Không giới hạn";
      if (topicId != null) {
        var topic = db.em.find(Topic.class, topicId);
        if (topic != null) topicName = sanitize(topic.name);
      }

      String groupTag = "CA_NHAN";
      if (reg.applicationId != null) {
        groupTag = appAliases.computeIfAbsent(reg.applicationId, k -> "NHOM_DON_" + (appAliases.size() + 1));
      }

      String note = reg.preference == null || reg.preference.isBlank() ? "" : sanitize(reg.preference);
      input.add(
          alias
              + " | role="
              + sanitize(reg.preferredRole)
              + " | score="
              + score
              + " | skills="
              + sanitize(skills)
              + " | topic="
              + topicName
              + " | group="
              + groupTag
              + (note.isEmpty() ? "" : " | note=" + note));
    }

    return replaceAliases(matching.suggestCandidates(input), aliasToName);
  }

  private static String sanitize(String s) {
    return s == null ? "" : s.replace('|', '/').replace('\n', ' ').replace('\r', ' ').strip();
  }

  static List<String> replaceAliases(List<String> suggestions, Map<String, String> aliasToName) {
    if (suggestions == null || suggestions.isEmpty()) return List.of();
    var out = new ArrayList<String>(suggestions.size());
    for (String text : suggestions) {
      if (text == null || text.isBlank()) continue;
      var matcher = ALIAS_PATTERN.matcher(text);
      var sb = new StringBuilder();
      while (matcher.find()) {
        String alias = matcher.group(1);
        String name = aliasToName.get(alias);
        matcher.appendReplacement(sb, Matcher.quoteReplacement(name != null ? name : alias));
      }
      matcher.appendTail(sb);
      out.add(sb.toString());
    }
    return out;
  }

  private String bucket(ParticipationRegistration x) {
    if (x.applicationId == null) return Objects.toString(x.preferredTopicId, "unassigned");
    var choice = topics.findRegistration(x.applicationId);
    return entries.findApplication(x.applicationId).getMatchingInput(choice);
  }

  public TeamPlan createDraft(String round) {
    var r = manage(round);
    var all = entries.findByRound(round);
    var weights = new HashMap<String, Double>();
    for (var x : all) weights.put(x.id, db.get(CourseCompetency.class, x.competencyId).getResult());
    var groups =
        all.stream()
            .sorted(Comparator.comparingDouble(x -> -weights.get(x.id)))
            .collect(Collectors.groupingBy(this::bucket));
    var plan = TeamPlan.draft(round);
    var rows = new ArrayList<TeamAllocation>();
    groups.values().forEach(g -> rows.addAll(matching.allocate(g, r.size())));
    plan.addAllocations(rows);
    plans.saveDraft(plan, rows);
    return plan;
  }

  public Object viewPlan(String id) {
    var p = plans.findPlan(id);
    allow(
        access.isCourseManager(db.get(TeamFormationRound.class, p.roundId).courseId, actor.user()));
    var regs = entries.findByRound(p.roundId);
    return Map.of(
        "plan",
        p,
        "allocations",
        plans.allocations(id),
        "registrations",
        regs,
        "competencies",
        regs.stream().map(x -> db.get(CourseCompetency.class, x.competencyId)).toList());
  }

  public void adjust(String id, int version, Map<String, String> changes) {
    var p = plans.findPlan(id);
    manage(p.roundId);
    p = db.lock(TeamPlan.class, id);
    var rows = plans.allocations(id);
    p.validate(entries.findByRound(p.roundId).size(), rows.size(), version);
    check(
        !changes.isEmpty()
            && rows.stream()
                .map(a -> a.registrationId)
                .collect(Collectors.toSet())
                .containsAll(changes.keySet()),
        "Sai mã đăng ký");
    for (var a : rows)
      if (changes.containsKey(a.registrationId)) p.adjust(a, changes.get(a.registrationId));
    db.bump(p);
  }
}
