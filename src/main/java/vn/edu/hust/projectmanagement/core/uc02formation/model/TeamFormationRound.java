package vn.edu.hust.projectmanagement.core.uc02formation.model;

import java.time.Instant;

public record TeamFormationRound(
        String id, String courseId, Instant openedAt, Instant closedAt, MatchingCriteria criteria) {

    /** Thời điểm đóng không còn thuộc đợt. */
    public boolean isOpen(Instant at) {
        return !at.isBefore(openedAt) && at.isBefore(closedAt);
    }
}
