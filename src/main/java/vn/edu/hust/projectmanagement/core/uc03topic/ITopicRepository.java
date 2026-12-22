package vn.edu.hust.projectmanagement.core.uc03topic;

import java.util.List;
import vn.edu.hust.projectmanagement.core.uc02formation.ProjectTeam;

public interface ITopicRepository {
  TopicRegistrationRound findRound(String id);

  TopicRegistration findRegistration(String app);

  TopicProposal findProposal(String id);

  List<TopicProposal> findProposals(String round);

  List<Topic> findTopics(String round);

  ProjectTeam findTeam(String app);

  ProjectTeam findTeamById(String id);

  Project findProject(String id);

  void saveTopic(Topic topic);

  void saveRound(TopicRegistrationRound round);

  void saveRegistration(TopicRegistration entry);

  void saveProposal(TopicProposal proposal);

  void saveWithProject(TopicRegistration entry, Project project);

  Project insertProjectIfAbsent(Project project);
}
