package vn.edu.hust.projectmanagement.core.uc01profile.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.projectmanagement.core.uc01profile.model.Grade;
import vn.edu.hust.projectmanagement.core.uc01profile.model.SkillEvidence;
import vn.edu.hust.projectmanagement.core.uc01profile.model.VerificationStatus;
import vn.edu.hust.projectmanagement.core.uc01profile.service.IEvidenceVerifier.VerificationResult;

class EvidenceServiceTest {

    private static final byte[] PDF = "%PDF-1.7 test".getBytes(StandardCharsets.US_ASCII);

    @TempDir
    private Path directory;
    private final InMemoryProfiles data = new InMemoryProfiles();
    private IEvidenceVerifier verifier = evidence -> VerificationResult.PENDING;
    private ProfileService profileService;
    private EvidenceService service;

    @BeforeEach
    void setUp() {
        data.enroll("an", "cs01", "SOFTWARE_ENGINEERING", InMemoryProfiles.CRITERIA);
        IGradeSource noGrades = new IGradeSource() {
            @Override
            public String name() {
                return "TEST";
            }

            @Override
            public List<Grade> fetchGrades(String studentId) {
                return List.of();
            }
        };
        var refresher = new CompetencyRefresher(
                data, List.of(new SoftwareEngineeringCalculator()), JsonMapper.shared());
        profileService = new ProfileService(data, noGrades, refresher, data);
        service = new EvidenceService(data, profileService, refresher,
                new FileEvidenceStorage(directory), evidence -> verifier.verify(evidence), data);
        profileService.updateProfile("u-an", List.of("Java"), null);
    }

    @Test
    @DisplayName("Minh chứng được xác minh nâng điểm năng lực")
    void verifiedEvidenceRaisesCompetency() {
        assertEquals(0.5, score());
        verifier = evidence -> {
            assertEquals("application/pdf", evidence.contentType());
            assertEquals(List.of("Java"), evidence.declaredSkills());
            return new VerificationResult(VerificationStatus.VERIFIED, Set.of("Java"));
        };

        SkillEvidence saved = service.addEvidence("u-an", PDF, " Chứng chỉ ");

        assertEquals("Chứng chỉ", saved.description());
        assertNotNull(saved.verifiedAt());
        assertEquals(1, score());
    }

    @Test
    @DisplayName("Dịch vụ xác minh lỗi thì minh chứng vẫn được lưu ở trạng thái chờ")
    void keepsEvidenceWhenVerifierFails() throws IOException {
        verifier = evidence -> {
            throw new IllegalStateException("AI không phản hồi");
        };

        SkillEvidence saved = service.addEvidence("u-an", PDF, null);

        assertEquals(VerificationStatus.PENDING, saved.status());
        assertNull(saved.verifiedAt());
        assertEquals(0.5, score());
        assertTrue(Arrays.equals(PDF, Files.readAllBytes(directory.resolve(saved.fileId()))));
    }

    @Test
    @DisplayName("Ghi database lỗi thì không để lại tệp mồ côi")
    void removesFileWhenDatabaseFails() throws IOException {
        data.failOnEvidence = true;

        assertThrows(IllegalStateException.class, () -> service.addEvidence("u-an", PDF, null));

        try (var files = Files.list(directory)) {
            assertEquals(0, files.count());
        }
        assertTrue(profileService.viewProfile("u-an").evidences().isEmpty());
    }

    @Test
    @DisplayName("Từ chối tệp rỗng, quá lớn, sai loại và mô tả quá dài")
    void rejectsInvalidFiles() throws IOException {
        assertStatus(400, new byte[0], null);
        assertStatus(413, Arrays.copyOf(PDF, EvidenceService.MAX_BYTES + 1), null);
        assertStatus(415, "<script>".getBytes(StandardCharsets.US_ASCII), null);
        assertStatus(400, PDF, "a".repeat(501));

        try (var files = Files.list(directory)) {
            assertEquals(0, files.count());
        }
    }

    private void assertStatus(int status, byte[] content, String description) {
        var error = assertThrows(ResponseStatusException.class,
                () -> service.addEvidence("u-an", content, description));
        assertEquals(status, error.getStatusCode().value());
    }

    private double score() {
        return profileService.viewCompetency("u-an", "cs01").orElseThrow().result().scores().getFirst().score();
    }
}
