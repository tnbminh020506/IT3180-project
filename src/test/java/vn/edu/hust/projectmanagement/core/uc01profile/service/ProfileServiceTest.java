package vn.edu.hust.projectmanagement.core.uc01profile.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.projectmanagement.core.uc01profile.model.CourseCompetency;
import vn.edu.hust.projectmanagement.core.uc01profile.model.Grade;
import vn.edu.hust.projectmanagement.core.uc01profile.model.StudentProfile;

class ProfileServiceTest {

    private final InMemoryProfiles data = new InMemoryProfiles();
    private final List<Grade> sourceGrades = new ArrayList<>();
    private ProfileService service;

    @BeforeEach
    void setUp() {
        data.managers.put("cs01", "ql");
        data.managers.put("cs02", "ql2");
        data.enroll("an", "cs01", "SOFTWARE_ENGINEERING", InMemoryProfiles.CRITERIA);
        data.enroll("an", "cs02", "DATABASE", InMemoryProfiles.CRITERIA.replace("Java", "SQL"));
        data.enroll("binh", "cs01", "SOFTWARE_ENGINEERING", InMemoryProfiles.CRITERIA);
        IGradeSource source = new IGradeSource() {
            @Override
            public String name() {
                return "TEST";
            }

            @Override
            public List<Grade> fetchGrades(String studentId) {
                return List.copyOf(sourceGrades);
            }
        };
        service = new ProfileService(data, source, new CompetencyRefresher(data, List.of(
                new SoftwareEngineeringCalculator(), new DatabaseCalculator()), JsonMapper.shared()), data);
    }

    @Test
    @DisplayName("Xem hồ sơ khi chưa có trả về hồ sơ rỗng và không ghi dữ liệu")
    void viewingDoesNotCreateProfile() {
        assertEquals(StudentProfile.EMPTY, service.viewProfile("u-an"));
        assertTrue(data.profiles.isEmpty());
    }

    @Test
    @DisplayName("Sửa kỹ năng tính lại năng lực của mọi học phần đang học")
    void updateRefreshesEveryCourse() {
        service.updateProfile("u-an", List.of("Java"), "Web");

        assertEquals(0.5, score("cs01"));
        assertEquals(0, score("cs02"));

        service.updateProfile("u-an", List.of("SQL"), "Web");

        assertEquals(0, score("cs01"));
        assertEquals(0.5, score("cs02"));
    }

    @Test
    @DisplayName("Tính lại không đổi id năng lực mà UC02 đang tham chiếu")
    void refreshKeepsCompetencyId() {
        service.updateProfile("u-an", List.of("Java"), null);
        String id = competency("cs01").id();

        service.updateProfile("u-an", List.of("Java", "SQL"), null);

        assertEquals(id, competency("cs01").id());
    }

    @Test
    @DisplayName("Danh sách kỹ năng được cắt khoảng trắng, bỏ mục trống và mục trùng")
    void cleansSkills() {
        var profile = service.updateProfile("u-an", List.of(" Java ", "java", "", "SQL"), null);

        assertEquals(List.of("Java", "SQL"), profile.skills());
    }

    @Test
    @DisplayName("Từ chối dữ liệu quá giới hạn hoặc thiếu danh sách kỹ năng")
    void rejectsInvalidInput() {
        assertStatus(400, () -> service.updateProfile("u-an", null, null));
        assertStatus(400, () -> service.updateProfile("u-an", List.of("a".repeat(101)), null));
        assertStatus(400, () -> service.updateProfile("u-an", List.of(), "a".repeat(5001)));
        assertStatus(400, () -> service.updateProfile("u-an",
                java.util.stream.IntStream.range(0, 31).mapToObj(i -> "s" + i).toList(), null));
        assertTrue(data.profiles.isEmpty());
    }

    @Test
    @DisplayName("Danh sách có phần tử null không gây lỗi hệ thống")
    void ignoresNullSkill() {
        assertTrue(service.updateProfile("u-an", Collections.singletonList(null), null).skills().isEmpty());
    }

    @Test
    @DisplayName("Lỗi khi tính năng lực thì hồ sơ giữ nguyên dữ liệu cũ")
    void rollsBackWhenCompetencyFails() {
        service.updateProfile("u-an", List.of("Java"), "Cũ");
        data.failOnCompetency = true;

        assertThrows(IllegalStateException.class,
                () -> service.updateProfile("u-an", List.of("SQL"), "Mới"));

        assertEquals(List.of("Java"), service.viewProfile("u-an").skills());
        assertEquals("Cũ", service.viewProfile("u-an").experience());
    }

    @Test
    @DisplayName("Học phần cấu hình sai bị bỏ qua, sinh viên vẫn lưu được hồ sơ")
    void skipsMisconfiguredCourses() {
        data.enroll("an", "cs03", "UNKNOWN", InMemoryProfiles.CRITERIA);
        data.enroll("an", "cs04", "DATABASE", "{\"skillWeight\": 2}");
        data.enroll("an", "cs05", "DATABASE", "{}");

        service.updateProfile("u-an", List.of("Java"), null);

        assertEquals(0.5, score("cs01"));
        assertTrue(data.findCompetency("cs03", "an").isEmpty());
        assertTrue(data.findCompetency("cs04", "an").isEmpty());
        assertTrue(data.findCompetency("cs05", "an").isEmpty());
    }

    @Test
    @DisplayName("Đồng bộ điểm cập nhật điểm đã có và tính lại năng lực")
    void syncUpdatesGrades() {
        service.updateProfile("u-an", List.of("Java"), null);
        assertTrue(competency("cs01").result().hasMissingGrades());

        sourceGrades.add(new Grade("IT1110", "20251", 5, 3));
        service.syncGrades("u-an");
        assertEquals(0.5, score("cs01"), 1e-9);

        sourceGrades.set(0, new Grade("IT1110", "20251", 10, 3));
        service.syncGrades("u-an");
        assertEquals(0.7, score("cs01"), 1e-9);
        assertEquals(1, service.viewProfile("u-an").grades().size());
        assertFalse(competency("cs01").result().hasMissingGrades());
    }

    @Test
    @DisplayName("Tạo hồ sơ cho học phần gọi lại không tạo trùng")
    void ensureProfilesIsRepeatable() {
        sourceGrades.add(new Grade("IT1110", "20251", 8, 3));

        assertEquals(new ProfileService.EnsureResult(2, 2), service.ensureProfiles("ql", "cs01"));
        assertEquals(new ProfileService.EnsureResult(2, 0), service.ensureProfiles("ql", "cs01"));
        assertEquals(1, service.viewProfile("u-binh").grades().size());
        assertFalse(competency("cs01").profileComplete());
    }

    @Test
    @DisplayName("Chỉ quản lý của đúng học phần được tạo hồ sơ")
    void onlyCourseManagerCanEnsure() {
        assertStatus(403, () -> service.ensureProfiles("ql2", "cs01"));
        assertStatus(403, () -> service.ensureProfiles("u-an", "cs01"));
        assertStatus(404, () -> service.ensureProfiles("ql", "none"));
        assertTrue(data.profiles.isEmpty());
    }

    @Test
    @DisplayName("Tài khoản không phải sinh viên và học phần không ghi danh bị từ chối")
    void checksStudentAccess() {
        assertStatus(403, () -> service.viewProfile("ql"));
        assertStatus(403, () -> service.updateProfile("ql", List.of(), null));
        assertStatus(403, () -> service.viewCompetency("u-binh", "cs02"));
        assertTrue(service.viewCompetency("u-binh", "cs01").isEmpty());
    }

    private CourseCompetency competency(String courseId) {
        return service.viewCompetency("u-an", courseId).orElseThrow();
    }

    private double score(String courseId) {
        return competency(courseId).result().scores().getFirst().score();
    }

    private static void assertStatus(int status, org.junit.jupiter.api.function.Executable action) {
        assertEquals(status, assertThrows(ResponseStatusException.class, action).getStatusCode().value());
    }
}
