package vn.edu.hust.projectmanagement.core.uc02formation.service;

import java.util.Optional;

/** Năng lực UC02 cần từ UC01. */
public interface ICompetencyReader {

    Optional<Competency> get(String studentId, String courseId);

    /** average là trung bình các điểm năng lực, từ 0 đến 1. */
    record Competency(String id, double average, boolean profileComplete) {
    }
}
