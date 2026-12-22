package vn.edu.hust.projectmanagement.core.uc02formation.repository;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class SqlFormationDirectory implements IFormationDirectory {

    private final JdbcClient jdbc;

    public SqlFormationDirectory(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Directory load(String roundId) {
        boolean finalized = jdbc.sql("""
                        select exists (select 1 from tm_team_plan
                                       where round_id = :roundId and status = 'FINAL')
                        """)
                .param("roundId", roundId).query(Boolean.class).single();
        return new Directory(findEntries(roundId), findApplications(roundId), finalized);
    }

    private List<Entry> findEntries(String roundId) {
        return jdbc.sql("""
                        select r.student_id, u.full_name, r.application_id, r.preferred_role,
                               r.preferred_topic_id, r.preference, m.id as member_id, m.team_role
                        from tm_participation_registration r
                        join tm_student s on s.id = r.student_id
                        join tm_user u on u.id = s.user_id
                        left join tm_project_team t on t.application_id = r.application_id
                        left join tm_team_member m on m.team_id = t.id and m.student_id = r.student_id
                        where r.round_id = :roundId
                        order by u.full_name, r.student_id
                        """)
                .param("roundId", roundId)
                .query((rs, row) -> new Entry(
                        rs.getString("student_id"), rs.getString("full_name"),
                        rs.getString("application_id"), rs.getString("preferred_role"),
                        rs.getString("preferred_topic_id"), rs.getString("preference"),
                        rs.getString("member_id"), rs.getString("team_role")))
                .list();
    }

    /** Bỏ các đơn không còn thành viên. */
    private List<ApplicationEntry> findApplications(String roundId) {
        return jdbc.sql("""
                        select a.id, t.name, a.sender_id, tr.topic_id, tr.status, t.id as team_id,
                               p.id as project_id, p.status as project_status,
                               tp.id as proposal_id, tp.content, f.content as feedback
                        from tm_team_application a
                        left join tm_project_team t on t.application_id = a.id
                        left join tm_topic_registration tr on tr.application_id = a.id
                        left join tm_project p on p.team_id = t.id
                        left join lateral (
                            select id, content from tm_topic_proposal
                            where registration_id = tr.id
                            order by version desc limit 1
                        ) tp on true
                        left join lateral (
                            select content from tm_proposal_feedback
                            where proposal_id = tp.id
                            order by at desc limit 1
                        ) f on true
                        where a.round_id = :roundId
                          and exists (select 1 from tm_participation_registration r
                                      where r.application_id = a.id)
                        order by t.name nulls last, a.id
                        """)
                .param("roundId", roundId)
                .query((rs, row) -> new ApplicationEntry(
                        rs.getString("id"), rs.getString("name"), rs.getString("sender_id"),
                        rs.getString("topic_id"), rs.getString("status"), rs.getString("team_id"),
                        rs.getString("project_id"), rs.getString("project_status"),
                        rs.getString("proposal_id"), rs.getString("content"), rs.getString("feedback")))
                .list();
    }

    @Override
    public List<TopicWindow> findTopicWindows(String courseId) {
        return jdbc.sql("""
                        select id, formation_round_id, opened_at, closed_at, allow_proposals
                        from tm_topic_registration_round
                        where course_id = :courseId
                        order by opened_at desc, id
                        """)
                .param("courseId", courseId)
                .query((rs, row) -> new TopicWindow(
                        rs.getString("id"), rs.getString("formation_round_id"),
                        rs.getObject("opened_at", OffsetDateTime.class).toInstant(),
                        rs.getObject("closed_at", OffsetDateTime.class).toInstant(),
                        rs.getBoolean("allow_proposals")))
                .list();
    }
}
