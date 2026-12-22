package vn.edu.hust.projectmanagement.core.uc03topic;

import java.time.Instant;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Profile("!demo")
@RestController
@RequestMapping("/api")
public class TopicController {
  private final TopicCatalogService catalog;
  private final ProjectAssignmentService projects;
  private final ProposalService proposals;

  public TopicController(
      TopicCatalogService catalog, ProjectAssignmentService projects, ProposalService proposals) {
    this.catalog = catalog;
    this.projects = projects;
    this.proposals = proposals;
  }

  record TopicWindow(Instant from, Instant until, boolean allowProposals) {}

  record CatalogItem(String name, String requirements, int limit) {}

  @PostMapping("/rounds/{id}/topic-rounds")
  public Object open(@PathVariable String id, @RequestBody TopicWindow w) {
    return catalog.openRound(id, w.from, w.until, w.allowProposals);
  }

  @PostMapping("/topic-rounds/{id}/close")
  public void close(@PathVariable String id) {
    catalog.closeRound(id);
  }

  @PostMapping("/topic-rounds/{id}/topics")
  public Object create(@PathVariable String id, @RequestBody CatalogItem t) {
    return catalog.createTopic(id, t.name, t.requirements, t.limit);
  }

  @GetMapping("/topic-rounds/{id}/topics")
  public Object list(@PathVariable String id) {
    return catalog.listTopics(id);
  }

  @PutMapping("/topics/{id}")
  public Object edit(@PathVariable String id, @RequestBody CatalogItem t) {
    return catalog.updateTopic(id, t.requirements);
  }

  @GetMapping("/topic-rounds/{id}/proposals")
  public Object proposals(@PathVariable String id) {
    return proposals.listProposals(id);
  }

  @GetMapping("/proposals/{id}")
  public Object proposal(@PathVariable String id) {
    return Map.of("proposal", proposals.viewProposal(id), "feedback", proposals.getFeedback(id));
  }

  @PostMapping("/proposals/{id}/feedback")
  public Object feedback(
      @PathVariable String id, @RequestParam String decision, @RequestBody String content) {
    return proposals.giveFeedback(id, decision, content);
  }

  @PutMapping("/proposals/{id}")
  public Object resubmit(@PathVariable String id, @RequestBody String content) {
    return proposals.resubmit(id, content);
  }

  @PostMapping("/proposals/{id}/switch")
  public Object change(@PathVariable String id, @RequestParam String topic) {
    return proposals.switchToCatalog(id, topic);
  }

  @PostMapping("/applications/{id}/finalize")
  public Object confirm(@PathVariable String id) {
    return projects.finalizeTopic(id);
  }

  @PutMapping("/projects/{id}/topic")
  public Object reassign(@PathVariable String id, @RequestParam String topic) {
    return projects.reassignTopic(id, topic);
  }
}
