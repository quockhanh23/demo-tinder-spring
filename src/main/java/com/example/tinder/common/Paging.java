package com.example.tinder.common;

import lombok.experimental.UtilityClass;
import org.springframework.data.domain.PageRequest;

/** Tạo PageRequest an toàn từ page/size client gửi lên. */
@UtilityClass
public class Paging {

    // FE lấy nhiều nhất 100 bản ghi/trang (danh sách match ở trang chat)
    public static final int MAX_SIZE = 100;

    /** size bị kẹp trong [1, 100], page âm coi như 0 -> không thể xin 1 triệu bản ghi một lúc. */
    public static PageRequest of(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_SIZE));
    }
}
