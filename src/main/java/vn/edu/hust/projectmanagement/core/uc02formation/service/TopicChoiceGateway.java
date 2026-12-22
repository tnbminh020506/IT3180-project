package vn.edu.hust.projectmanagement.core.uc02formation.service;

/** UC03 cài đặt để nhận lựa chọn đề tài đi kèm đơn nhóm. */
public interface TopicChoiceGateway {

    /** Đúng một trong hai trường có giá trị. */
    record TopicChoice(String topicId, String proposal) {
    }

    /** Đề tài hết chỗ thì trả đối tượng có status FULL, không ném lỗi, để đơn nhóm không bị hủy theo. */
    Object submit(String applicationId, String studentId, TopicChoice choice);
}
