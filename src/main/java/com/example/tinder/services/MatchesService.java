package com.example.tinder.services;

public interface MatchesService {

    boolean like(Long idUserAction, Long idUserAffected);

    void dislike(Long idUserAction, Long idUserAffected);

    /** Đang match với idOther người đó còn hoạt động và không ai chặn ai (tức là nhắn tin được). */
    boolean isMatched(Long idUser, Long idOther);

    void unMatch(Long idUser, Long idUserUnMatch);

    void dropHeart(Long idUserAction, Long idUserAffected);

    /** Hoàn tác lượt quẹt (like / dislike) gần nhất, trả về id người vừa được hoàn tác. */
    Long undoLastSwipe(Long idUser);
}
