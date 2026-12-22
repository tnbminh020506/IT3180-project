package vn.edu.hust.projectmanagement.core.uc02formation.api;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.projectmanagement.core.uc02formation.model.ParticipationRegistration;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamMatching.Candidate;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamPlanningService;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamRegistrationService;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamRegistrationService.ApplicationResult;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TeamRegistrationService.Preference;
import vn.edu.hust.projectmanagement.core.uc02formation.service.TopicChoiceGateway.TopicChoice;

/** Các thao tác của sinh viên trong đợt phân nhóm. */
@RestController
@RequestMapping("/api")
public class TeamRegistrationController {

    private final TeamRegistrationService registrations;
    private final TeamPlanningService planning;

    public TeamRegistrationController(TeamRegistrationService registrations, TeamPlanningService planning) {
        this.registrations = registrations;
        this.planning = planning;
    }

    public record ApplicationRequest(Map<String, String> roles, String additionalCriteria, TopicChoice choice) {
    }

    @PostMapping("/rounds/{roundId}/registration")
    @ResponseStatus(HttpStatus.CREATED)
    public ParticipationRegistration register(
            Principal principal, @PathVariable String roundId, @RequestBody Preference body) {
        return registrations.register(CurrentUser.id(principal), roundId, body);
    }

    @PutMapping("/rounds/{roundId}/registration")
    public ParticipationRegistration change(
            Principal principal, @PathVariable String roundId, @RequestBody Preference body) {
        return registrations.change(CurrentUser.id(principal), roundId, body);
    }

    @PostMapping("/rounds/{roundId}/applications")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResult createApplication(
            Principal principal, @PathVariable String roundId, @RequestBody ApplicationRequest body) {
        return registrations.createApplication(CurrentUser.id(principal), roundId,
                body.roles(), body.additionalCriteria(), body.choice());
    }

    @PutMapping("/rounds/{roundId}/application/{applicationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void joinApplication(
            Principal principal, @PathVariable String roundId, @PathVariable String applicationId) {
        registrations.joinApplication(CurrentUser.id(principal), roundId, applicationId);
    }

    @PostMapping("/applications/{applicationId}/representative")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void becomeRepresentative(Principal principal, @PathVariable String applicationId) {
        registrations.becomeRepresentative(CurrentUser.id(principal), applicationId);
    }

    @GetMapping("/applications/{applicationId}/candidates")
    public List<Candidate> candidates(Principal principal, @PathVariable String applicationId) {
        return planning.suggest(CurrentUser.id(principal), applicationId);
    }
}
