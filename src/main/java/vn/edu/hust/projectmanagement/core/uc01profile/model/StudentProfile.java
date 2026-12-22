package vn.edu.hust.projectmanagement.core.uc01profile.model;

import java.util.List;
import java.util.Locale;

public record StudentProfile(
        List<String> skills, String experience, List<SkillEvidence> evidences, List<Grade> grades) {

    public static final StudentProfile EMPTY = new StudentProfile(List.of(), null, List.of(), List.of());

    public StudentProfile {
        skills = List.copyOf(skills);
        evidences = List.copyOf(evidences);
        grades = List.copyOf(grades);
    }

    /** Kỹ năng có minh chứng nhưng không khai trong hồ sơ vẫn là MISSING. */
    public SkillStatus statusOf(String skill) {
        if (skills.stream().noneMatch(declared -> sameSkill(declared, skill))) {
            return SkillStatus.MISSING;
        }
        boolean verified = evidences.stream()
                .filter(SkillEvidence::isValid)
                .flatMap(evidence -> evidence.verifiedSkills().stream())
                .anyMatch(name -> sameSkill(name, skill));
        return verified ? SkillStatus.VERIFIED : SkillStatus.SELF_DECLARED;
    }

    private static boolean sameSkill(String a, String b) {
        return normalize(a).equals(normalize(b));
    }

    private static String normalize(String skill) {
        return skill.strip().toLowerCase(Locale.ROOT);
    }
}
