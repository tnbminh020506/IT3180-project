package vn.edu.hust.projectmanagement.core.uc01profile.model;

import java.util.List;

public record CompetencyResult(List<CompetencyScore> scores, boolean hasMissingGrades) {

    public CompetencyResult {
        scores = List.copyOf(scores);
    }
}
