package vn.edu.hust.projectmanagement.core.uc02formation;

import java.util.List;

public interface IRegistrationRepository {
  ParticipationRegistration findByStudent(String round, String student);

  List<ParticipationRegistration> findByRound(String round);

  void save(ParticipationRegistration item);

  TeamApplication saveApplication(TeamApplication a);

  TeamApplication findApplication(String id);
}
