package vn.edu.hust.projectmanagement.core.uc02formation.service;

import java.util.Optional;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CompetencyScore;
import vn.edu.hust.projectmanagement.core.uc01profile.service.CourseCompetencyQuery;

@Component
class ProfileCompetencyReader implements ICompetencyReader {

    private final CourseCompetencyQuery query;

    ProfileCompetencyReader(CourseCompetencyQuery query) {
        this.query = query;
    }

    @Override
    public Optional<Competency> get(String studentId, String courseId) {
        return query.find(courseId, studentId).map(view -> new Competency(
                view.competencyId(),
                view.scores().stream().mapToDouble(CompetencyScore::score).average().orElse(0),
                view.profileComplete()));
    }
}
