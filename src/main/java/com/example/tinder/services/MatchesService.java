package com.example.tinder.services;

public interface MatchesService {

    /** Like 1 người; trả về true nếu 2 người đã like nhau (match). */
    boolean like(Long idUserAction, Long idUserAffected);

    void dislike(Long idUserAction, Long idUserAffected);

    /** Bỏ match: xoá match, khoá cuộc trò chuyện, 2 người không gặp lại nhau khi quẹt. */
    void unmatch(Long idUser, Long idUserUnmatch);

    /** Thả tim cho 1 người (mỗi người chỉ thả 1 lần cho cùng 1 người). */
    void dropHeart(Long idUserAction, Long idUserAffected);
}
