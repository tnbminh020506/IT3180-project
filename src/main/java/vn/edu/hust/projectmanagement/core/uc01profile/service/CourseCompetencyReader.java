package vn.edu.hust.projectmanagement.core.uc01profile.service;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CourseCompetency;
import vn.edu.hust.projectmanagement.core.uc01profile.repository.IProfileRepository;

@Component
class CourseCompetencyReader implements CourseCompetencyQuery {

    private final IProfileRepository profiles;

    CourseCompetencyReader(IProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Override
    public Optional<CourseCompetencyView> find(String courseId, String studentId) {
        return profiles.findCompetency(courseId, studentId).map(CourseCompetencyReader::view);
    }

    @Override
    public List<CourseCompetencyView> findAll(String courseId) {
        return profiles.findCompetencies(courseId).stream().map(CourseCompetencyReader::view).toList();
    }

    private static CourseCompetencyView view(CourseCompetency c) {
        return new CourseCompetencyView(c.id(), c.courseId(), c.studentId(), c.result().scores(),
                c.result().hasMissingGrades(), c.profileComplete(), c.calculatedAt());
    }
}
