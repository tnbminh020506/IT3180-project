package vn.edu.hust.projectmanagement.core.uc02formation.repository;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc02formation.service.INotificationChannel;

/** Lưu thông báo trong tm_notification, cùng giao dịch với việc chốt nhóm. */
@Component
public class SqlNotificationChannel implements INotificationChannel {

    private final JdbcClient jdbc;

    public SqlNotificationChannel(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void send(String planId, List<Notification> notifications) {
        for (Notification notification : notifications) {
            jdbc.sql("""
                            insert into tm_notification (plan_id, student_id, message)
                            values (:planId, :studentId, :message)
                            on conflict (plan_id, student_id) do nothing
                            """)
                    .param("planId", planId)
                    .param("studentId", notification.studentId())
                    .param("message", notification.message())
                    .update();
        }
    }
}
