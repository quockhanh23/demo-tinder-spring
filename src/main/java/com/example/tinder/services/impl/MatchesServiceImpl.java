package com.example.tinder.services.impl;

import com.example.tinder.common.BlockStatus;
import com.example.tinder.common.UserStatus;
import com.example.tinder.constant.MessageConstants;
import com.example.tinder.dto.UserInfo;
import com.example.tinder.exception.InvalidException;
import com.example.tinder.models.Conversation;
import com.example.tinder.models.DislikeUser;
import com.example.tinder.models.DropHeartMessage;
import com.example.tinder.models.LikeUser;
import com.example.tinder.models.Matches;
import com.example.tinder.models.User;
import com.example.tinder.repositories.BlockRepository;
import com.example.tinder.repositories.ConversationRepository;
import com.example.tinder.repositories.DislikeUserRepository;
import com.example.tinder.repositories.DropHeartRepository;
import com.example.tinder.repositories.LikeUserRepository;
import com.example.tinder.repositories.MatchesRepository;
import com.example.tinder.repositories.UserRepository;
import com.example.tinder.services.ConversationService;
import com.example.tinder.services.MatchesService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Date;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class MatchesServiceImpl implements MatchesService {

    private final MatchesRepository matchesRepository;
    private final LikeUserRepository likeUserRepository;
    private final DislikeUserRepository dislikeUserRepository;
    private final DropHeartRepository dropHeartRepository;
    private final BlockRepository blockRepository;
    private final UserRepository userRepository;
    private final ConversationService conversationService;
    private final ConversationRepository conversationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    @Transactional
    public boolean like(Long idUserAction, Long idUserAffected) {
        // Khoá trước mọi câu đọc khác: 2 người like nhau cùng lúc sẽ chạy lần lượt,
        // người sau chắc chắn thấy like của người trước -> không sót / không tạo trùng match
        lockPair(idUserAction, idUserAffected);
        checkValid(idUserAction, idUserAffected);
        checkSelfActive(idUserAction);
        checkActive(idUserAffected);
        checkNotBlocked(idUserAction, idUserAffected);
        // Đổi ý: trước đó đã dislike thì bỏ dislike
        dislikeUserRepository.deleteByIdUserActionAndIdUserAffected(idUserAction, idUserAffected);
        if (!likeUserRepository.existsByIdUserActionAndIdUserAffected(idUserAction, idUserAffected)) {
            LikeUser likeUser = new LikeUser();
            likeUser.setIdUserAction(idUserAction);
            likeUser.setIdUserAffected(idUserAffected);
            likeUserRepository.save(likeUser);
        }

        // Người kia chưa like mình -> chưa match
        if (!likeUserRepository.existsByIdUserActionAndIdUserAffected(idUserAffected, idUserAction)) {
            return false;
        }

        // Đã match từ trước (vd: bấm thích ở tab khác rồi) -> không báo match lần nữa
        if (matchesRepository.existsMatch(idUserAction, idUserAffected)) {
            return false;
        }
        // Cả 2 đã like nhau -> tạo match + cuộc trò chuyện
        Matches matches = new Matches();
        matches.setIdUser1(idUserAction);
        matches.setIdUser2(idUserAffected);
        matches.setStatus("MATCHED");
        matchesRepository.save(matches);

        Conversation conversation = conversationService
                .saveConversation(idUserAction, idUserAffected);
        // Nếu trước đó đã bỏ match rồi match lại thì mở lại cuộc trò chuyện cũ
        if (MessageConstants.CONVERSATION_UNMATCHED.equals(conversation.getStatus())) {
            conversation.setStatus(null);
            conversation.setUpdatedAt(new Date()); // vừa match lại -> lên đầu danh sách chat
            conversationRepository.save(conversation);
        }
        // Chỉ gửi thông báo khi transaction đã commit thành công
        Long idConversation = conversation.getId();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                // Match đã lưu xong: gửi thông báo lỗi thì chỉ ghi log, không biến request thành lỗi 500
                try {
                    notifyMatch(idUserAction, idUserAffected, idConversation);
                } catch (RuntimeException e) {
                    log.warn("Gửi thông báo match {} - {} thất bại: {}", idUserAction, idUserAffected, e.getMessage());
                }
            }
        });
        return true;
    }

    @Override
    @Transactional
    public void dislike(Long idUserAction, Long idUserAffected) {
        saveDislike(idUserAction, idUserAffected, false);
    }

    private void saveDislike(Long idUserAction, Long idUserAffected, boolean fromUnmatch) {
        lockPair(idUserAction, idUserAffected);
        checkValid(idUserAction, idUserAffected);
        if (matchesRepository.existsMatch(idUserAction, idUserAffected)) {
            throw new InvalidException("Hai bạn đang match, hãy bỏ match trước");
        }
        // Đổi ý: trước đó đã like thì bỏ like (để người kia like lại cũng không match)
        likeUserRepository.deleteByIdUserActionAndIdUserAffected(idUserAction, idUserAffected);
        if (!dislikeUserRepository.existsByIdUserActionAndIdUserAffected(idUserAction, idUserAffected)) {
            DislikeUser dislikeUser = new DislikeUser();
            dislikeUser.setIdUserAction(idUserAction);
            dislikeUser.setIdUserAffected(idUserAffected);
            dislikeUser.setFromUnmatch(fromUnmatch);
            dislikeUserRepository.save(dislikeUser);
        }
    }

    @Override
    public boolean isMatched(Long idUser, Long idOther) {
        return matchesRepository.existsMatch(idUser, idOther)
                && !blockRepository.existsBlockBetween(idUser, idOther, BlockStatus.BLOCKED)
                && userRepository.findById(idOther)
                .map(u -> u.getStatus() == null || u.getStatus() == UserStatus.ACTIVE).orElse(false);
    }

    @Override
    @Transactional
    public void unMatch(Long idUser, Long idUserUnMatch) {
        lockPair(idUser, idUserUnMatch);
        checkValid(idUser, idUserUnMatch);
        if (matchesRepository.deleteMatch(idUser, idUserUnMatch) == 0) {
            throw new InvalidException("Hai bạn chưa match");
        }
        // Xoá like của CẢ 2 phía: muốn match lại thì cả 2 phải like lại từ đầu
        // (trước đây like của người kia còn nguyên -> người bỏ match chỉ cần like lại là tự match)
        likeUserRepository.deleteByIdUserActionAndIdUserAffected(idUserUnMatch, idUser);
        // Like của người bỏ match được saveDislike() xoá và đổi thành dislike -> không hiện lại khi quẹt
        saveDislike(idUser, idUserUnMatch, true);

        // Khoá cuộc trò chuyện (vẫn giữ lịch sử tin nhắn)
        try {
            Conversation conversation = conversationService
                    .getConversation(idUser, idUserUnMatch);
            conversation.setStatus(MessageConstants.CONVERSATION_UNMATCHED);
            conversation.setUpdatedAt(new Date());
            conversationRepository.save(conversation);
        } catch (InvalidException ignored) {
            // không có cuộc trò chuyện thì bỏ qua
        }

        // Báo realtime cho cả 2 người (mọi tab) qua kênh "/user/{idUser}/queue/unmatches" để FE cập nhật danh sách
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    messagingTemplate.convertAndSend("/user/" + idUser + "/queue/unmatches",
                            Map.of("idUser", idUserUnMatch));
                    messagingTemplate.convertAndSend("/user/" + idUserUnMatch + "/queue/unmatches",
                            Map.of("idUser", idUser));
                } catch (RuntimeException e) {
                    log.warn("Gửi thông báo bỏ match {} - {} thất bại: {}", idUser, idUserUnMatch, e.getMessage());
                }
            }
        });
    }

    /**
     * Gửi thông báo match realtime cho cả 2 người qua kênh "/user/{idUser}/queue/matches".
     * Nội dung: thông tin người kia + id cuộc trò chuyện để mở chat ngay.
     */
    private void notifyMatch(Long userA, Long userB, Long idConversation) {
        UserInfo infoA = UserInfo.from(userRepository.findById(userA).orElseThrow());
        UserInfo infoB = UserInfo.from(userRepository.findById(userB).orElseThrow());
        messagingTemplate.convertAndSend("/user/" + userA + "/queue/matches",
                Map.of("idConversation", idConversation, "matchedUser", infoB));
        messagingTemplate.convertAndSend("/user/" + userB + "/queue/matches",
                Map.of("idConversation", idConversation, "matchedUser", infoA));
    }

    @Override
    @Transactional
    public void dropHeart(Long idUserAction, Long idUserAffected) {
        lockPair(idUserAction, idUserAffected); // bấm 2 lần cùng lúc chỉ lưu và báo 1 lần
        checkValid(idUserAction, idUserAffected);
        checkSelfActive(idUserAction);
        checkActive(idUserAffected);
        checkNotBlocked(idUserAction, idUserAffected);
        if (matchesRepository.existsMatch(idUserAction, idUserAffected)) {
            throw new InvalidException("Hai bạn đã match, hãy nhắn tin trực tiếp");
        }
        if (!dropHeartRepository.existsByIdUserDropHeartAndIdUserReceive(idUserAction, idUserAffected)) {
            DropHeartMessage heart = new DropHeartMessage();
            heart.setIdUserDropHeart(idUserAction);
            heart.setIdUserReceive(idUserAffected);
            dropHeartRepository.save(heart);
            // Báo realtime cho người được thả tim qua kênh "/user/{idUser}/queue/hearts",
            // sau khi đã commit để FE tải lại danh sách là thấy ngay
            UserInfo sender = UserInfo.from(userRepository.findById(idUserAction).orElseThrow());
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    try {
                        messagingTemplate.convertAndSend("/user/" + idUserAffected + "/queue/hearts",
                                Map.of("fromUser", sender));
                    } catch (RuntimeException e) {
                        log.warn("Gửi thông báo thả tim {} -> {} thất bại: {}", idUserAction, idUserAffected, e.getMessage());
                    }
                }
            });
        }
    }

    @Override
    @Transactional
    public Long undoLastSwipe(Long idUser) {
        // Khoá trước mọi câu đọc khác (đọc trước thì transaction giữ dữ liệu cũ, không thấy match vừa tạo).
        // Chỉ cần khoá mình: like / dislike / unmatch liên quan tới mình đều khoá dòng này
        lockPair(idUser, idUser);
        LikeUser lastLike = likeUserRepository.findFirstByIdUserActionOrderByIdDesc(idUser).orElse(null);
        DislikeUser lastDislike = dislikeUserRepository.findLastSwipe(idUser).orElse(null);
        if (lastLike == null && lastDislike == null) {
            throw new InvalidException("Không có lượt quẹt nào để hoàn tác");
        }
        // Like và dislike nằm ở 2 bảng khác nhau -> so thời gian tạo để biết lượt nào mới hơn
        boolean undoLike = lastDislike == null
                || (lastLike != null && !lastLike.getCreatedAt().before(lastDislike.getCreatedAt()));
        Long idUserAffected = undoLike ? lastLike.getIdUserAffected() : lastDislike.getIdUserAffected();
        int deleted;
        if (undoLike) {
            if (matchesRepository.existsMatch(idUser, idUserAffected)) {
                throw new InvalidException("Hai bạn đã match, hãy dùng bỏ match nếu muốn");
            }
            deleted = likeUserRepository.deleteRow(lastLike.getId());
        } else {
            deleted = dislikeUserRepository.deleteRow(lastDislike.getId());
        }
        // Bấm hoàn tác cùng lúc ở nhiều tab: chỉ 1 request được tính
        if (deleted == 0) throw new InvalidException("Lượt quẹt này vừa được hoàn tác");
        return idUserAffected;
    }

    private void lockPair(Long a, Long b) {
        if (a != null && b != null) userRepository.lockPair(a, b);
    }

    private void checkNotBlocked(Long a, Long b) {
        if (blockRepository.existsBlockBetween(a, b, BlockStatus.BLOCKED)) {
            throw new InvalidException("Không thể thao tác với người đã block / bị block");
        }
    }

    /**
     * Người nhận phải còn hoạt động (không like / thả tim cho tài khoản bị khoá, đã xoá, tạm ẩn)
     * và không phải admin (admin không hiện ở trang Khám phá, gọi API trực tiếp cũng không được).
     */
    private void checkActive(Long idUser) {
        User user = userRepository.findById(idUser).orElse(null);
        if (user == null) return; // checkValid đã báo "User không tồn tại"
        if (user.getStatus() != null && user.getStatus() != UserStatus.ACTIVE) {
            throw new InvalidException("Người dùng này hiện không hoạt động");
        }
        if (hasAdminRole(user)) {
            throw new InvalidException("Không thể thao tác với tài khoản này");
        }
    }

    /**
     * Mình đang tạm ẩn, hoặc là admin, thì không like / thả tim được
     * (người kia không thấy mình trong danh sách nào / không thích lại được).
     */
    private void checkSelfActive(Long idUser) {
        User user = userRepository.findById(idUser).orElse(null);
        if (user == null) return; // checkValid đã báo "User không tồn tại"
        if (user.getStatus() != null && user.getStatus() != UserStatus.ACTIVE) {
            throw new InvalidException(MessageConstants.SELF_INACTIVE);
        }
        if (hasAdminRole(user)) {
            throw new InvalidException("Tài khoản admin không dùng được chức năng này");
        }
    }

    private static boolean hasAdminRole(User user) {
        return user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> MessageConstants.ROLE_ADMIN.equals(role.getName()));
    }

    private void checkValid(Long a, Long b) {
        if (Objects.equals(a, b)) throw new InvalidException("Không thể thao tác với chính mình");
        if (!userRepository.existsById(a) || !userRepository.existsById(b)) {
            throw new InvalidException("User không tồn tại");
        }
    }
}
