package vn.edu.hust.projectmanagement.core.uc01profile;

import java.util.List;

public interface IGradeSource {
  List<Grade> fetchGrades(String student);
}
