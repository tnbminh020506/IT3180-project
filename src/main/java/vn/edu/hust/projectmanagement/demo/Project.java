package vn.edu.hust.projectmanagement.demo;

import java.time.Instant;
import java.util.*;
import static vn.edu.hust.projectmanagement.demo.DemoRules.*;

final class Project {
    record Task(String id, String title, Instant due, String owner, int version,
                int progress, String updateId, String report, boolean approved) {
        void editable(int expected) {
            check(version == expected && !approved, "Bản cũ hoặc đã duyệt");
        }
        Task claim(String actor, int expected) {
            editable(expected);
            check(owner == null, "Đã có người nhận");
            return new Task(id, title, due, actor, version+1, 0, null, null, false);
        }
        Task update(String actor, int expected, int percent, String text) {
            allow(actor.equals(owner));
            editable(expected);
            check(percent >= 0 && percent <= 100, "Tiến độ không hợp lệ");
            return new Task(id, title, due, owner, version+1, percent, DemoRules.id(), required(text), false);
        }
        Task approve(int expected, String latest) {
            editable(expected);
            check(progress == 100 && required(latest).equals(updateId), "Chưa báo xong hoặc sai bản");
            return new Task(id, title, due, owner, version+1, progress, updateId, report, true);
        }
    }
    record Pair(String sender, String recipient) {}
    record Result(String member, Double score, int missing) {}
    record Snapshot(Instant at, String topic, List<Task> tasks, Map<String,Result> reviews) {}
    record Appeal(String reason, String decision, double oldGrade, Double newGrade) {}

    final Formation.Team team;
    final Map<String,Task> tasks = new LinkedHashMap<>();
    final Map<String,String> assignments = new HashMap<>();
    final List<String> comments = new ArrayList<>();
    final Map<Pair,Map<String,Integer>> forms = new HashMap<>();
    final Map<String,Double> grades = new TreeMap<>();
    final Map<String,Appeal> appeals = new TreeMap<>();
    Set<String> criteria;
    Instant deadline;
    Map<String,Result> finals;
    Snapshot snapshot;
    boolean published;

    Project(Formation.Team team) { this.team = team; }
    void member(String actor) { allow(team.members.contains(actor)); }
    void active() { check(snapshot == null, "Dự án đã kết thúc"); }
    void staff(String actor) { allow(TEACHER.equals(actor) || team.leader.equals(actor)); }

    Task create(String actor, String title, Instant due, Instant now) {
        allow(actor.equals(team.leader));
        active();
        check(required(due).isAfter(now), "Hạn phải ở tương lai");
        return save(new Task(id(), required(title), due, null, 0, 0, null, null, false));
    }

    Task save(Task task) {
        active();
        tasks.put(task.id(), task);
        return task;
    }

    Task assign(String actor, Task task, String recipient, int version) {
        allow(team.leader.equals(actor));
        member(recipient);
        active();
        task.editable(version);
        check(task.owner() == null && !assignments.containsKey(task.id()), "Đã phân công");
        assignments.put(task.id(), recipient);
        return save(new Task(task.id(), task.title(), task.due(), null, version+1, 0, null, null, false));
    }

    Task accept(String actor, Task task, int version) {
        allow(actor.equals(assignments.get(task.id())));
        Task accepted = save(task.claim(actor, version));
        assignments.remove(task.id());
        return accepted;
    }

    void open(String actor, Set<String> items, Instant until, Instant now) {
        allow(TEACHER.equals(actor));
        active();
        check(deadline == null && required(until).isAfter(now), "Đợt đã mở hoặc sai hạn");
        check(!required(items).isEmpty(), "Thiếu tiêu chí");
        items.forEach(DemoRules::required);
        criteria = Set.copyOf(items);
        deadline = until;
    }

    void review(String actor, String target, Map<String,Integer> scores, boolean edit, Instant now) {
        member(actor);
        member(target);
        active();
        check(!actor.equals(target) && deadline != null && now.isBefore(deadline), "Sai đối tượng hoặc ngoài hạn");
        Pair pair = new Pair(actor, target);
        check(forms.containsKey(pair) == edit, "Phiếu đã tồn tại hoặc không tìm thấy để sửa");
        check(required(scores).keySet().equals(criteria)
            && scores.values().stream().allMatch(v -> v != null && v >= 0 && v <= 10), "Sai tiêu chí hoặc điểm");
        forms.put(pair, Map.copyOf(scores));
    }

    Map<String,Result> aggregate(String actor, Instant now) {
        allow(TEACHER.equals(actor));
        check(deadline != null && !now.isBefore(deadline), "Chưa kết thúc đợt");
        Map<String,Result> results = new TreeMap<>();
        for (String m : team.members) {
            var received = forms.entrySet().stream().filter(e -> e.getKey().recipient().equals(m)).toList();
            var mean = received.stream().flatMap(e -> e.getValue().values().stream())
                .mapToInt(Integer::intValue).average();
            results.put(m, new Result(m, mean.isPresent() ? mean.getAsDouble() : null,
                team.members.size()-1-received.size()));
        }
        return Map.copyOf(results);
    }

    void confirm(String actor, Instant now) {
        allow(TEACHER.equals(actor));
        if (finals == null) finals = aggregate(actor, now);
    }

    void finish(String actor, Instant now) {
        allow(TEACHER.equals(actor));
        active();
        check(!tasks.isEmpty() && finals != null && finals.keySet().containsAll(team.members)
            && finals.values().stream().noneMatch(r -> r.score() == null), "Thiếu nhiệm vụ hoặc điểm chéo đã chốt");
        double common = 10.0 * tasks.values().stream().filter(Task::approved).count() / tasks.size();
        snapshot = new Snapshot(now, team.topic, List.copyOf(tasks.values()), finals);
        finals.forEach((m,r) -> grades.put(m, (common + r.score()) / 2));
    }

    void publish(String actor) {
        allow(TEACHER.equals(actor));
        check(snapshot != null, "Chưa tổng kết");
        published = true;
    }

    double myGrade(String actor) {
        member(actor);
        check(published, "Chưa công bố");
        return grades.get(actor);
    }

    void appeal(String actor, String reason) {
        double grade = myGrade(actor);
        check(appeals.putIfAbsent(actor, new Appeal(required(reason), null, grade, null)) == null, "Đã gửi");
    }

    void resolve(String actor, String student, String decision, Double grade) {
        allow(TEACHER.equals(actor));
        Appeal old = lookup(appeals, student);
        check(old.decision() == null && (grade == null || grade >= 0 && grade <= 10), "Đã xử lý hoặc sai điểm");
        appeals.put(student, new Appeal(old.reason(), required(decision), old.oldGrade(), grade));
        if (grade != null) grades.put(student, grade);
    }
}
