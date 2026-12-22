package vn.edu.hust.projectmanagement.demo;

import java.time.Instant;
import java.util.*;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import static vn.edu.hust.projectmanagement.demo.DemoRules.*;

@RestController
@Profile("demo")
@RequestMapping("/demo")
public class DemoController {
    final Formation course = new Formation();

    public DemoController() {
        course.capacity.put("web", 2);
        course.capacity.put("ai", 1);
    }

    @PostMapping("/profiles")
    public synchronized void ensure(@RequestHeader("X-Actor") String actor) {
        course.ensureProfiles(actor);
    }

    @PutMapping("/profiles/{student}")
    public synchronized Object profile(@RequestHeader("X-Actor") String actor, @PathVariable String student,
            @RequestParam(required=false) String skills, @RequestParam(required=false) Integer grade) {
        return course.update(actor, student, skills, grade);
    }

    @GetMapping("/profile")
    public synchronized Object mine(@RequestHeader("X-Actor") String actor) {
        return lookup(course.profiles, actor);
    }

    @PostMapping("/register")
    public synchronized Object register(@RequestHeader("X-Actor") String actor, @RequestParam String topic,
            @RequestParam(required=false) List<String> members) {
        if (members != null) return course.group(actor, members, topic).view();
        course.register(actor, topic);
        return Map.of("preference", topic);
    }

    @PostMapping("/draft")
    public synchronized Object draft(@RequestHeader("X-Actor") String actor, @RequestParam int size) {
        course.draft(actor, size);
        return Map.of("teams", teams(actor), "waiting", List.copyOf(course.waiting));
    }

    @GetMapping("/teams")
    public synchronized List<Formation.TeamView> teams(@RequestHeader("X-Actor") String actor) {
        return course.teams.values().stream().filter(t -> t.members.contains(actor)
            || MANAGER.equals(actor) || TEACHER.equals(actor)).map(Formation.Team::view).toList();
    }

    @PostMapping("/teams/{id}/{action}")
    public synchronized Object team(@RequestHeader("X-Actor") String actor, @PathVariable String id,
            @PathVariable String action, @RequestParam(required=false) String topic,
            @RequestParam(required=false) String leader) {
        var team = lookup(course.teams, id);
        switch (action) {
            case "choose" -> course.choose(actor, team, required(topic));
            case "finalize" -> course.finalizeTeam(actor, team, required(leader));
            case "confirm" -> course.finalizeTopic(actor, team);
            case "reassign" -> course.reassign(actor, team, required(topic));
            default -> check(false, "Sai thao tác");
        }
        return team.view();
    }

    @PostMapping("/projects/{id}/tasks")
    public synchronized Object create(@RequestHeader("X-Actor") String actor, @PathVariable String id,
            @RequestParam String title, @RequestParam Instant due) {
        return lookup(course.projects, id).create(actor, title, due, Instant.now());
    }

    @PostMapping("/projects/{id}/tasks/{task}/{action}")
    public synchronized Object task(@RequestHeader("X-Actor") String actor, @PathVariable String id,
            @PathVariable String task, @PathVariable String action, @RequestParam int version,
            @RequestParam(required=false) Integer progress, @RequestParam(required=false) String report,
            @RequestParam(required=false) String updateId) {
        Project p = lookup(course.projects, id);
        p.member(actor);
        var current = lookup(p.tasks, task);
        return switch (action) {
            case "claim" -> {
                check(!p.assignments.containsKey(task), "Đã có phân công chờ nhận");
                yield p.save(current.claim(actor, version));
            }
            case "accept" -> p.accept(actor, current, version);
            case "update" -> p.save(current.update(actor, version, required(progress), report));
            case "approve" -> {
                allow(actor.equals(p.team.leader));
                yield p.save(current.approve(version, updateId));
            }
            case "delete" -> {
                allow(actor.equals(p.team.leader));
                p.active();
                current.editable(version);
                check(current.report() == null, "Đã có báo cáo");
                p.assignments.remove(task);
                yield p.tasks.remove(task);
            }
            default -> throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND);
        };
    }

    @PostMapping("/projects/{id}/tasks/{task}/assign")
    public synchronized Object assign(@RequestHeader("X-Actor") String actor, @PathVariable String id,
            @PathVariable String task, @RequestParam String recipient, @RequestParam int version) {
        Project p = lookup(course.projects, id);
        return p.assign(actor, lookup(p.tasks, task), recipient, version);
    }

    @GetMapping("/projects/{id}/tasks")
    public synchronized Object list(@RequestHeader("X-Actor") String actor, @PathVariable String id,
            @RequestParam(defaultValue="mine") String filter) {
        Project p = lookup(course.projects, id);
        if (filter.equals("mine") || filter.equals("available")) p.member(actor);
        else p.staff(actor);
        Instant now = Instant.now();
        return p.tasks.values().stream().filter(t -> switch(filter) {
            case "mine" -> actor.equals(t.owner()) || actor.equals(p.assignments.get(t.id()));
            case "available" -> t.owner() == null && !p.assignments.containsKey(t.id());
            case "pending" -> !t.approved() && t.progress() == 100;
            case "overdue" -> !t.approved() && t.due().isBefore(now);
            default -> true;
        }).toList();
    }

    @GetMapping("/projects/{id}/comments")
    public synchronized Object comments(@RequestHeader("X-Actor") String actor, @PathVariable String id) {
        Project p = lookup(course.projects, id);
        if (!TEACHER.equals(actor)) p.member(actor);
        return List.copyOf(p.comments);
    }

    @PostMapping("/projects/{id}/comments")
    public synchronized Object comment(@RequestHeader("X-Actor") String actor, @PathVariable String id,
            @RequestParam String text) {
        Project p = lookup(course.projects, id);
        p.staff(actor);
        p.active();
        p.comments.add(actor + ": " + required(text));
        return List.copyOf(p.comments);
    }

    @PostMapping("/projects/{id}/reviews")
    public synchronized void open(@RequestHeader("X-Actor") String actor, @PathVariable String id,
            @RequestParam Set<String> criteria, @RequestParam Instant until) {
        lookup(course.projects, id).open(actor, criteria, until, Instant.now());
    }

    @GetMapping("/projects/{id}/form")
    public synchronized Object form(@RequestHeader("X-Actor") String actor, @PathVariable String id) {
        Project p = lookup(course.projects, id);
        p.member(actor);
        check(p.deadline != null, "Chưa mở đợt");
        return Map.of("criteria",p.criteria, "deadline",p.deadline,
            "targets",p.team.members.stream().filter(m -> !m.equals(actor)).toList());
    }

    @PostMapping("/projects/{id}/reviews/{student}")
    public synchronized void review(@RequestHeader("X-Actor") String actor, @PathVariable String id,
            @PathVariable String student, @RequestBody Map<String,Integer> scores,
            @RequestParam(defaultValue="false") boolean edit) {
        lookup(course.projects, id).review(actor, student, scores, edit, Instant.now());
    }

    @PostMapping("/projects/{id}/{action}")
    public synchronized Object results(@RequestHeader("X-Actor") String actor, @PathVariable String id,
            @PathVariable String action, @RequestParam(required=false) String reason,
            @RequestParam(required=false) String student, @RequestParam(required=false) Double grade) {
        Project p = lookup(course.projects, id);
        Instant now = Instant.now();
        switch (action) {
            case "aggregate": return p.aggregate(actor, now);
            case "confirm": p.confirm(actor, now); return p.finals;
            case "finish": p.finish(actor, now); return Map.copyOf(p.grades);
            case "publish": p.publish(actor); return Map.copyOf(p.grades);
            case "appeal": p.appeal(actor, reason); return p.appeals.get(actor);
            case "resolve": p.resolve(actor, student, reason, grade); return p.appeals.get(student);
            default: throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/projects/{id}/grade")
    public synchronized Object grade(@RequestHeader("X-Actor") String actor, @PathVariable String id) {
        Project p = lookup(course.projects, id);
        return Map.of("grade", p.myGrade(actor), "appeal", Optional.ofNullable(p.appeals.get(actor)));
    }
}
