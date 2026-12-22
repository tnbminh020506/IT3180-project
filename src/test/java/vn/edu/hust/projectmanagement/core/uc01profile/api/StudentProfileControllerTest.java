package vn.edu.hust.projectmanagement.core.uc01profile.api;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.hust.projectmanagement.core.uc01profile.model.Grade;
import vn.edu.hust.projectmanagement.core.uc01profile.model.SkillEvidence;
import vn.edu.hust.projectmanagement.core.uc01profile.model.StudentProfile;
import vn.edu.hust.projectmanagement.core.uc01profile.model.VerificationStatus;
import vn.edu.hust.projectmanagement.core.uc01profile.service.EvidenceService;
import vn.edu.hust.projectmanagement.core.uc01profile.service.ProfileService;

class StudentProfileControllerTest {

    private static final Principal AN = () -> "u-an";
    private static final SkillEvidence EVIDENCE = new SkillEvidence("ev1", "OTHER", "secret-file", "Chứng chỉ",
            VerificationStatus.VERIFIED, Set.of("Java"), Instant.parse("2026-12-07T08:20:00Z"));

    private final ProfileService profiles = mock(ProfileService.class);
    private final EvidenceService evidences = mock(EvidenceService.class);
    private final MockMvc mvc =
            MockMvcBuilders.standaloneSetup(new StudentProfileController(profiles, evidences)).build();

    @Test
    @DisplayName("Hồ sơ trả về đúng cấu trúc giao diện đang đọc và không lộ mã tệp")
    void returnsShapeUsedByFrontend() throws Exception {
        when(profiles.viewProfile("u-an")).thenReturn(new StudentProfile(
                List.of("Java"), "Web", List.of(EVIDENCE), List.of(new Grade("IT1110", "20251", 8.5, 4))));

        mvc.perform(get("/api/profile").principal(AN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.skills[0]").value("Java"))
                .andExpect(jsonPath("$.profile.experience").value("Web"))
                .andExpect(jsonPath("$.grades[0].courseCode").value("IT1110"))
                .andExpect(jsonPath("$.evidence", hasSize(1)))
                .andExpect(jsonPath("$.evidence[0].verificationStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.evidence[0].fileId").doesNotExist());
    }

    @Test
    @DisplayName("Sửa hồ sơ chỉ đọc kỹ năng và kinh nghiệm, bỏ qua điểm gửi kèm")
    void updateIgnoresGrades() throws Exception {
        when(profiles.updateProfile(any(), any(), any())).thenReturn(StudentProfile.EMPTY);

        mvc.perform(put("/api/profile").principal(AN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skills\":[\"Java\"],\"experience\":\"Web\",\"grades\":[{\"score\":10}]}"))
                .andExpect(status().isOk());

        verify(profiles).updateProfile("u-an", List.of("Java"), "Web");
    }

    @Test
    @DisplayName("Tải minh chứng gửi nội dung tệp và mô tả")
    void uploadsEvidence() throws Exception {
        when(evidences.addEvidence(eq("u-an"), any(), eq("Chứng chỉ"))).thenReturn(EVIDENCE);

        mvc.perform(multipart("/api/profile/evidence")
                        .file(new MockMultipartFile("file", "%PDF-".getBytes()))
                        .param("description", "Chứng chỉ").principal(AN))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("ev1"));
    }

    @Test
    @DisplayName("Năng lực chưa tính trả NOT_READY")
    void reportsMissingCompetency() throws Exception {
        when(profiles.viewCompetency("u-an", "cs01")).thenReturn(Optional.empty());

        mvc.perform(get("/api/courses/cs01/competency").principal(AN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NOT_READY"))
                .andExpect(jsonPath("$.scores", hasSize(0)));
    }

    @Test
    @DisplayName("Quản lý tạo hồ sơ và lỗi quyền được chuyển thành 403")
    void ensuresProfiles() throws Exception {
        when(profiles.ensureProfiles("ql", "cs01")).thenReturn(new ProfileService.EnsureResult(45, 12));
        when(profiles.ensureProfiles("u-an", "cs01"))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN));

        mvc.perform(post("/api/courses/cs01/profiles").principal(() -> "ql"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdProfiles").value(12));
        mvc.perform(post("/api/courses/cs01/profiles").principal(AN)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Chưa đăng nhập nhận 401")
    void requiresLogin() throws Exception {
        mvc.perform(get("/api/profile")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/profile/sync")).andExpect(status().isUnauthorized());
        verifyNoInteractions(profiles);
    }
}
