package vn.edu.hust.projectmanagement.demo;

import java.util.*;
import static vn.edu.hust.projectmanagement.demo.DemoRules.*;

// One demo course and one formation round. The controller serializes commands.
final class Formation {
    record Profile(String student, String skills, Integer grade, double competency) {}
    record TeamView(String id, List<String> members, String leader, String topic,
                    String representative, boolean confirmed, boolean official, String project) {}

    static final class Team {
        final String id = id();
        final List<String> members;
        String leader, topic, representative, project;
        boolean confirmed;
        Team(List<String> members) { this.members = List.copyOf(members); }
        TeamView view() {
            return new TeamView(id, members, leader, topic, representative, confirmed, leader != null, project);
        }
    }

    final Map<String, Profile> profiles = new TreeMap<>();
    final Map<String, String> preferences = new TreeMap<>();
    final Map<String, Team> teams = new LinkedHashMap<>();
    final Map<String, Project> projects = new HashMap<>();
    final Map<String, Integer> capacity = new TreeMap<>();
    final Set<String> waiting = new TreeSet<>();

    void ensureProfiles(String actor) {
        allow(MANAGER.equals(actor));
        for (String student : ROSTER)
            profiles.putIfAbsent(student, new Profile(student, "", null, 0));
    }

    Profile update(String actor, String student, String skills, Integer grade) {
        allow(grade == null ? actor.equals(student) : MANAGER.equals(actor));
        Profile old = lookup(profiles, student);
        if (grade != null) check(grade >= 0 && grade <= 10, "Điểm ngoài thang");
        String next = grade == null ? required(skills) : old.skills();
        Integer score = grade == null ? old.grade() : grade;
        Profile result = new Profile(student, next, score, (score == null ? 0 : score * .8) + (next.isBlank() ? 0 : 1));
        profiles.put(student, result);
        return result;
    }

    void register(String student, String topic) {
        allow(ROSTER.contains(student));
        check(!lookup(profiles, student).skills().isBlank(), "Hồ sơ chưa đủ");
        lookup(capacity, topic);
        check(preferences.putIfAbsent(student, topic) == null, "Đã đăng ký");
    }

    Team group(String actor, List<String> members, String topic) {
        allow(required(members).contains(actor));
        lookup(capacity, topic);
        check(new HashSet<>(members).size() == members.size(), "Trùng thành viên");
        for (String m : members) {
            check(!lookup(profiles, m).skills().isBlank(), "Hồ sơ chưa đủ");
            check(!preferences.containsKey(m), "Đã đăng ký");
        }
        Team team = new Team(members);
        teams.put(team.id, team);
        members.forEach(m -> preferences.put(m, topic));
        // A full topic must not discard the application.
        if (available(topic)) choose(actor, team, topic);
        return team;
    }

    boolean available(String topic) {
        return teams.values().stream().filter(t -> topic.equals(t.topic)).count() < lookup(capacity, topic);
    }

    void choose(String actor, Team team, String topic) {
        allow(team.members.contains(actor));
        check(team.representative == null, "Nhóm đã có đại diện");
        check(available(topic), "Đề tài đầy, giữ đơn để chọn lại");
        team.topic = topic;
        team.representative = actor;
    }

    void draft(String actor, int size) {
        allow(MANAGER.equals(actor));
        check(size >= 2 && size <= ROSTER.size(), "Quy mô nhóm không hợp lệ");
        Set<String> pending = new TreeSet<>(preferences.keySet());
        teams.values().forEach(t -> pending.removeAll(t.members));
        waiting.clear();
        for (String topic : capacity.keySet()) {
            var bucket = pending.stream().filter(m -> topic.equals(preferences.get(m)))
                .sorted(Comparator.comparingDouble(m -> -profiles.get(m).competency())).toList();
            int i = 0;
            while (i + size <= bucket.size()) {
                Team team = new Team(bucket.subList(i, i + size));
                teams.put(team.id, team);
                i += size;
            }
            waiting.addAll(bucket.subList(i, bucket.size()));
        }
    }

    void finalizeTeam(String actor, Team team, String leader) {
        allow(MANAGER.equals(actor));
        check(team.members.contains(leader) && team.leader == null, "Trưởng nhóm không hợp lệ hoặc đã chốt");
        team.leader = leader;
        tryCreateProject(team);
    }

    void finalizeTopic(String actor, Team team) {
        allow(TEACHER.equals(actor));
        check(team.topic != null, "Chưa có thành viên xác nhận đề tài");
        team.confirmed = true;
        tryCreateProject(team);
    }

    private void tryCreateProject(Team team) {
        if (team.leader == null || !team.confirmed || team.project != null) return;
        team.project = id();
        projects.put(team.project, new Project(team));
    }

    void reassign(String actor, Team team, String topic) {
        allow(TEACHER.equals(actor));
        Project project = lookup(projects, team.project);
        check(project.snapshot == null, "Dự án đã kết thúc");
        check(topic.equals(team.topic) || available(topic), "Đề tài đầy");
        // The project references this team, so both views share a single topic.
        team.topic = topic;
    }
}
