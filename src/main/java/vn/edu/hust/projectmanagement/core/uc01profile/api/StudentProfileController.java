package vn.edu.hust.projectmanagement.core.uc01profile.api;

import java.io.IOException;
import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CompetencyScore;
import vn.edu.hust.projectmanagement.core.uc01profile.model.Grade;
import vn.edu.hust.projectmanagement.core.uc01profile.model.SkillEvidence;
import vn.edu.hust.projectmanagement.core.uc01profile.model.StudentProfile;
import vn.edu.hust.projectmanagement.core.uc01profile.model.VerificationStatus;
import vn.edu.hust.projectmanagement.core.uc01profile.service.EvidenceService;
import vn.edu.hust.projectmanagement.core.uc01profile.service.ProfileService;

@RestController
@RequestMapping("/api")
public class StudentProfileController {

    private final ProfileService profiles;
    private final EvidenceService evidences;

    public StudentProfileController(ProfileService profiles, EvidenceService evidences) {
        this.profiles = profiles;
        this.evidences = evidences;
    }

    public record ProfileContent(List<String> skills, String experience) {
    }

    public record EvidenceView(
            String id, String description, VerificationStatus verificationStatus,
            Set<String> verifiedSkills, Instant verifiedAt) {

        static EvidenceView of(SkillEvidence e) {
            return new EvidenceView(e.id(), e.description(), e.status(), e.verifiedSkills(), e.verifiedAt());
        }
    }

    public record ProfileView(ProfileContent profile, List<Grade> grades, List<EvidenceView> evidence) {

        static ProfileView of(StudentProfile p) {
            return new ProfileView(new ProfileContent(p.skills(), p.experience()), p.grades(),
                    p.evidences().stream().map(EvidenceView::of).toList());
        }
    }

    public record CompetencyView(
            String status, List<CompetencyScore> scores, boolean hasMissingGrades, Instant calculatedAt) {
    }

    @GetMapping("/profile")
    public ProfileView view(Principal principal) {
        return ProfileView.of(profiles.viewProfile(userId(principal)));
    }

    @PutMapping("/profile")
    public ProfileView update(Principal principal, @RequestBody ProfileContent body) {
        return ProfileView.of(profiles.updateProfile(userId(principal), body.skills(), body.experience()));
    }

    @PostMapping("/profile/evidence")
    @ResponseStatus(HttpStatus.CREATED)
    public EvidenceView upload(
            Principal principal,
            @RequestParam(required = false) MultipartFile file,
            @RequestParam(required = false) String description) throws IOException {
        byte[] content = file == null ? null : file.getBytes();
        return EvidenceView.of(evidences.addEvidence(userId(principal), content, description));
    }

    @PostMapping("/profile/sync")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sync(Principal principal) {
        profiles.syncGrades(userId(principal));
    }

    @GetMapping("/courses/{courseId}/competency")
    public CompetencyView competency(Principal principal, @PathVariable String courseId) {
        return profiles.viewCompetency(userId(principal), courseId)
                .map(c -> new CompetencyView("READY", c.result().scores(),
                        c.result().hasMissingGrades(), c.calculatedAt()))
                .orElseGet(() -> new CompetencyView("NOT_READY", List.of(), false, null));
    }

    @PostMapping("/courses/{courseId}/profiles")
    public ProfileService.EnsureResult ensure(Principal principal, @PathVariable String courseId) {
        return profiles.ensureProfiles(userId(principal), courseId);
    }

    private static String userId(Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập");
        }
        return principal.getName();
    }
}
