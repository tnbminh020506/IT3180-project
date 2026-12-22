package vn.edu.hust.projectmanagement.core.uc02formation.service;

import java.util.List;

public interface INotificationChannel {

    record Notification(String studentId, String message) {
    }

    void send(String planId, List<Notification> notifications);
}
