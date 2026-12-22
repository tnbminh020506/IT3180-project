package vn.edu.hust.projectmanagement.core.uc02formation.service;

import java.util.List;
import vn.edu.hust.projectmanagement.core.uc02formation.model.MatchingCriteria;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ParticipationRegistration;
import vn.edu.hust.projectmanagement.core.uc02formation.model.TeamAllocation;

/** Cách ghép nhóm tự động. Kết quả luôn chỉ là bản nháp. */
public interface ITeamFormationStrategy {

    List<TeamAllocation> create(List<MatchingItem> items, MatchingCriteria criteria);

    record MatchingItem(ParticipationRegistration registration, double competency) {
    }
}
