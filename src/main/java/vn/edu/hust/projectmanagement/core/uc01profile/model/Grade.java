package vn.edu.hust.projectmanagement.core.uc01profile.model;

/** Điểm thang 10 lấy từ nguồn chính thức. */
public record Grade(String courseCode, String semester, double score, int credits) {

    public Grade {
        if (score < 0 || score > 10) {
            throw new IllegalArgumentException("score phải từ 0 đến 10");
        }
        if (credits <= 0) {
            throw new IllegalArgumentException("credits phải lớn hơn 0");
        }
    }
}
