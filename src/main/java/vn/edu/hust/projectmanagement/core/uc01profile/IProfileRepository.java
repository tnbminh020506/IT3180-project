package vn.edu.hust.projectmanagement.core.uc01profile;

public interface IProfileRepository {
  StudentProfile findByStudentId(String s);

  StudentProfile insertIfAbsent(String s);

  void save(StudentProfile p);

  CourseCompetency findCompetency(String p, String c);

  void saveCompetency(CourseCompetency c);
}
