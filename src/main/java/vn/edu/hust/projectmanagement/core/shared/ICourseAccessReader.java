package vn.edu.hust.projectmanagement.core.shared;

public interface ICourseAccessReader {
  boolean isInstructor(String course, String user);

  boolean isCourseManager(String course, String user);
}
