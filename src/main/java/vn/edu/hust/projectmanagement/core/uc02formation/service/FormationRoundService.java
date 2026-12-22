package vn.edu.hust.projectmanagement.core.uc02formation.service;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.hust.projectmanagement.core.uc02formation.model.MatchingCriteria;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamFormationRound;
import vn.edu.hust.projectmanagement.core.uc02formation.repository.ITeamRepository;

@Service
@Transactional
public class FormationRoundService {

    private final ITeamRepository teams;
    private final FormationAccess access;

    public FormationRoundService(ITeamRepository teams, FormationAccess access) {
        this.teams = teams;
        this.access = access;
    }

    public TeamFormationRound open(String userId, String courseId, Instant from, Instant until, int size) {
        access.requireManager(userId, courseId);
        if (from == null || until == null || !from.isBefore(until)) {
            throw new ResponseStatusException(BAD_REQUEST, "Thời gian kết thúc phải sau thời gian bắt đầu");
        }
        TeamFormationRound round = new TeamFormationRound(UUID.randomUUID().toString(), courseId,
                from, until, new MatchingCriteria(size, List.of()));
        teams.addRound(round);
        return round;
    }

    public void changeSize(String userId, String roundId, int size) {
        access.requireManager(userId, access.findRound(roundId).courseId());
        TeamFormationRound round = access.lockUnfinalized(roundId);
        teams.saveCriteria(roundId, round.criteria().withSize(size));
    }

    @Transactional(readOnly = true)
    public List<TeamFormationRound> list(String userId, String courseId) {
        access.requireCourseMember(userId, courseId);
        return teams.findRounds(courseId);
    }

    /** Kiểm tra người xem thuộc học phần của đợt. */
    @Transactional(readOnly = true)
    public TeamFormationRound view(String userId, String roundId) {
        TeamFormationRound round = access.findRound(roundId);
        access.requireCourseMember(userId, round.courseId());
        return round;
    }
}
