package vn.edu.hust.projectmanagement.core.uc01profile;

public interface ICompetencyReader {
  CourseCompetency get(String student, String course);

  boolean isProfileComplete(String student);
}
