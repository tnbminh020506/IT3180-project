package vn.edu.hust.projectmanagement.core.uc01profile;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Course;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.Student;

@Profile("!demo")
@Service
@Transactional
public class ProfileService {
  private final Db db;
  private final IProfileRepository repo;
  private final IGradeSource grades;
  private final IEvidenceStorage storage;
  private final IEvidenceVerifier verifier;
  private final List<ICompetencyCalculator> calculators;

  public ProfileService(
      Db db,
      IProfileRepository repo,
      IGradeSource grades,
      IEvidenceStorage storage,
      IEvidenceVerifier verifier,
      List<ICompetencyCalculator> calculators) {
    this.db = db;
    this.repo = repo;
    this.grades = grades;
    this.storage = storage;
    this.verifier = verifier;
    this.calculators = calculators;
  }

  public StudentProfile getOrCreateProfile(String student) {
    var p = repo.insertIfAbsent(student);
    syncGrades(student);
    return p;
  }

  public void syncGrades(String student) {
    var p = lockProfile(student);
    var incoming = grades.fetchGrades(student);
    p.applyGradeUpdates(incoming);
    for (var g : incoming) {
      var old =
          db.one(
              Grade.class,
              "profileId=?1 and courseCode=?2 and semester=?3",
              p.id,
              g.courseCode,
              g.semester);
      if (old == null) db.add(g);
      else {
        old.applyCorrection(g.score);
        old.credits = g.credits;
      }
    }
    refreshAllCompetencies(p);
  }

  StudentProfile lockProfile(String s) {
    return db.lock(StudentProfile.class, found(repo.findByStudentId(s)).id);
  }

  public StudentProfile updateProfile(String student, List<String> skills, String experience) {
    var p = lockProfile(student);
    allow(p.canEdit(student));
    p.updateSkills(skills);
    p.updateExperience(experience);
    refreshAllCompetencies(p);
    return p;
  }

  public SkillEvidence addEvidence(
      String student, org.springframework.web.multipart.MultipartFile file, String description) {
    var e = new SkillEvidence();
    e.evidenceType = Objects.toString(file.getContentType(), "application/octet-stream");
    e.updateDescription(description);
    e.fileId = storage.upload(file);
    org.springframework.transaction.support.TransactionSynchronizationManager
        .registerSynchronization(
            new org.springframework.transaction.support.TransactionSynchronization() {
              public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) storage.discard(e.fileId);
              }
            });
    e.recordVerification(verifier.verify(file));
    var p = lockProfile(student);
    p.attachEvidence(e);
    db.add(e);
    refreshAllCompetencies(p);
    return e;
  }

  void refreshAllCompetencies(StudentProfile p) {
    repo.save(p);
    var grades = db.list(Grade.class, "profileId=?1", p.id);
    var evidence = db.list(SkillEvidence.class, "profileId=?1", p.id);
    for (var c : getEnrolledCourses(p.studentId)) refreshCourseCompetency(p, c, grades, evidence);
  }

  void refreshCourseCompetency(
      StudentProfile p, Course c, List<Grade> grades, List<SkillEvidence> evidence) {
    var value = repo.findCompetency(p.id, c.id);
    if (value == null) {
      value = new CourseCompetency(p, c);
    }
    c.configure(calculators);
    value.updateResult(c.getCalculator().calculate(p, grades, evidence, c), grades.isEmpty());
    repo.saveCompetency(value);
  }

  public Student student(String id) {
    return db.get(Student.class, id);
  }

  public List<Course> getEnrolledCourses(String student) {
    return db.list(
        Course.class,
        "id in(select e.courseId from RowEnrollment e where e.studentId=?1)",
        student);
  }

  public Object viewProfile(String s) {
    var p = found(repo.findByStudentId(s));
    return Map.of(
        "profile",
        p,
        "grades",
        db.list(Grade.class, "profileId=?1", p.id),
        "evidence",
        db.list(SkillEvidence.class, "profileId=?1", p.id),
        "competencies",
        db.list(CourseCompetency.class, "profileId=?1", p.id),
        "courses",
        getEnrolledCourses(s));
  }
}
