package vn.edu.hust.projectmanagement.core.uc01profile.model;

/** Tình trạng của một kỹ năng mà tiêu chí yêu cầu. */
public enum SkillStatus {
    /** Có trong hồ sơ và có minh chứng hợp lệ. */
    VERIFIED,
    /** Có trong hồ sơ nhưng chưa có minh chứng hợp lệ. */
    SELF_DECLARED,
    /** Không có trong hồ sơ. */
    MISSING
}
