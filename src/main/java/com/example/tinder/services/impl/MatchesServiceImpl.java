package com.example.tinder.services.impl;

import com.example.tinder.common.BlockStatus;
import com.example.tinder.constant.MessageConstants;
import com.example.tinder.dto.UserInfo;
import com.example.tinder.exception.InvalidException;
import com.example.tinder.models.Conversation;
import com.example.tinder.models.DislikeUser;
import com.example.tinder.models.DropHeartMessage;
import com.example.tinder.models.LikeUser;
import com.example.tinder.models.Matches;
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
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Date;
import java.util.Map;
import java.util.Objects;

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
        checkValid(idUserAction, idUserAffected);
        checkNotBlocked(idUserAction, idUserAffected);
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

        // Cả 2 đã like nhau -> tạo match + cuộc trò chuyện
        if (!matchesRepository.existsMatch(idUserAction, idUserAffected)) {
            Matches matches = new Matches();
            matches.setIdUser1(idUserAction);
            matches.setIdUser2(idUserAffected);
            matches.setStatus("MATCHED");
            matchesRepository.save(matches);

            Conversation conversation = conversationService
                    .saveConversation(String.valueOf(idUserAction), String.valueOf(idUserAffected));
            // Nếu trước đó đã bỏ match rồi match lại thì mở lại cuộc trò chuyện cũ
            if (MessageConstants.CONVERSATION_UNMATCHED.equals(conversation.getStatus())) {
                conversation.setStatus(null);
                conversationRepository.save(conversation);
            }
            // Chỉ gửi thông báo khi transaction đã commit thành công
            Long idConversation = conversation.getId();
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    notifyMatch(idUserAction, idUserAffected, idConversation);
                }
            });
        }
        return true;
    }

    @Override
    public void dislike(Long idUserAction, Long idUserAffected) {
        checkValid(idUserAction, idUserAffected);
        if (!dislikeUserRepository.existsByIdUserActionAndIdUserAffected(idUserAction, idUserAffected)) {
            DislikeUser dislikeUser = new DislikeUser();
            dislikeUser.setIdUserAction(idUserAction);
            dislikeUser.setIdUserAffected(idUserAffected);
            dislikeUserRepository.save(dislikeUser);
        }
    }

    @Override
    @Transactional
    public void unmatch(Long idUser, Long idUserUnmatch) {
        checkValid(idUser, idUserUnmatch);
        if (matchesRepository.deleteMatch(idUser, idUserUnmatch) == 0) {
            throw new InvalidException("Hai bạn chưa match");
        }
        // Đổi like của người bỏ match thành dislike -> 2 người không hiện lại cho nhau khi quẹt
        likeUserRepository.deleteByIdUserActionAndIdUserAffected(idUser, idUserUnmatch);
        dislike(idUser, idUserUnmatch);

        // Khoá cuộc trò chuyện (vẫn giữ lịch sử tin nhắn)
        try {
            Conversation conversation = conversationService
                    .getConversation(String.valueOf(idUser), String.valueOf(idUserUnmatch));
            conversation.setStatus(MessageConstants.CONVERSATION_UNMATCHED);
            conversation.setUpdatedAt(new Date());
            conversationRepository.save(conversation);
        } catch (InvalidException ignored) {
            // không có cuộc trò chuyện thì bỏ qua
        }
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
    public void dropHeart(Long idUserAction, Long idUserAffected) {
        checkValid(idUserAction, idUserAffected);
        checkNotBlocked(idUserAction, idUserAffected);
        if (!dropHeartRepository.existsByIdUserDropHeartAndIdUserReceive(idUserAction, idUserAffected)) {
            DropHeartMessage heart = new DropHeartMessage();
            heart.setIdUserDropHeart(idUserAction);
            heart.setIdUserReceive(idUserAffected);
            dropHeartRepository.save(heart);
        }
    }

    private void checkNotBlocked(Long a, Long b) {
        if (blockRepository.existsBlockBetween(a, b, BlockStatus.BLOCKED)) {
            throw new InvalidException("Không thể thao tác với người đã block / bị block");
        }
    }

    private void checkValid(Long a, Long b) {
        if (Objects.equals(a, b)) throw new InvalidException("Không thể thao tác với chính mình");
        if (!userRepository.existsById(a) || !userRepository.existsById(b)) {
            throw new InvalidException("User không tồn tại");
        }
    }
}
