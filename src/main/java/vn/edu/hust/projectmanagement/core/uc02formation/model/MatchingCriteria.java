package vn.edu.hust.projectmanagement.core.uc02formation.model;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

import java.util.List;
import org.springframework.web.server.ResponseStatusException;

/** Tiêu chí của một đợt, lưu trong tm_team_formation_round.criteria. */
public record MatchingCriteria(int size, List<String> requiredRoles) {

    private static final int MIN_SIZE = 2;
    private static final int MAX_SIZE = 20;

    public MatchingCriteria {
        if (size < MIN_SIZE || size > MAX_SIZE) {
            throw new ResponseStatusException(BAD_REQUEST, "Mỗi nhóm cần từ 2 đến 20 người");
        }
        requiredRoles = requiredRoles == null ? List.of() : List.copyOf(requiredRoles);
    }

    public MatchingCriteria withSize(int newSize) {
        return new MatchingCriteria(newSize, requiredRoles);
    }
}
