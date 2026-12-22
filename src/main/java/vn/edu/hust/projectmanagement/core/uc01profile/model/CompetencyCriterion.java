package vn.edu.hust.projectmanagement.core.uc01profile.model;

import java.util.List;

/** Một năng lực, cùng các kỹ năng và môn học dùng để đánh giá năng lực đó. */
public record CompetencyCriterion(String code, List<String> skills, List<String> courseCodes) {

    public CompetencyCriterion {
        skills = List.copyOf(skills);
        courseCodes = List.copyOf(courseCodes);
        if (skills.isEmpty()) {
            throw new IllegalArgumentException("Năng lực " + code + " cần ít nhất một kỹ năng");
        }
    }
}
