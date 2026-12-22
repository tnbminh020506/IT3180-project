package vn.edu.hust.projectmanagement.core.uc01profile.service;

import vn.edu.hust.projectmanagement.core.uc01profile.model.Grade;
import java.util.List;

/** Nguồn điểm chính thức, chỉ đọc. */
public interface IGradeSource {

    String name();

    List<Grade> fetchGrades(String studentId);
}
