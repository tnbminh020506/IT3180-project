package vn.edu.hust.projectmanagement.core.uc01profile;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.List;
import java.util.stream.Collectors;
import vn.edu.hust.projectmanagement.core.shared.Course;

public class WeightedCalculator {
  protected double score(
      StudentProfile p, List<Grade> grades, List<SkillEvidence> evidence, Course c, String field) {
    var policy = c.criteriaNode();
    double w = policy.path(field).asDouble(0.7);
    check(w >= 0 && w <= 1, "Trọng số không hợp lệ");
    double academic =
        grades.stream().mapToDouble(g -> g.score * g.credits).sum()
            / Math.max(1, grades.stream().mapToInt(g -> g.credits).sum());
    var verified =
        evidence.stream()
            .filter(SkillEvidence::isValid)
            .flatMap(e -> JSON.readTree(e.verifiedSkills).valueStream())
            .map(x -> x.asString())
            .collect(Collectors.toSet());
    var skills = JSON.readTree(p.skills);
    double skill =
        skills
            .valueStream()
            .mapToDouble(x -> verified.contains(x.asString()) ? 10 : 5)
            .average()
            .orElse(0);
    return w * academic + (1 - w) * skill;
  }
}
