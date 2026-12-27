package com.example.tinder.constant;

public class MessageConstants {

    public static final int MIN_AGE = 18;
    public static final int MAX_AGE = 120;

    public static final String NOT_FOUND = "Không tìm thấy";
    public static final String SELF_INACTIVE = "Tài khoản của bạn đang tạm ẩn nên không thực hiện được thao tác này";

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_USER = "USER";

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_DELETED = "DELETED";

    // Trạng thái tin nhắn
    public static final String MESSAGE_SENT = "SENT";
    public static final String MESSAGE_SEEN = "SEEN";

    // Trạng thái báo cáo vi phạm
    public static final String REPORT_PENDING = "PENDING";    // chờ admin xử lý
    public static final String REPORT_RESOLVED = "RESOLVED";  // đã khoá người bị báo cáo
    public static final String REPORT_REJECTED = "REJECTED";  // admin bỏ qua

    // Trạng thái cuộc trò chuyện
    public static final String CONVERSATION_UNMATCHED = "UNMATCHED";
}
