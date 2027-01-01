package com.example.tinder.services.impl;

import com.example.tinder.common.BlockStatus;
import com.example.tinder.constant.MessageConstants;
import com.example.tinder.dto.UserInfo;
import com.example.tinder.exception.InvalidException;
import com.example.tinder.models.Block;
import com.example.tinder.repositories.BlockRepository;
import com.example.tinder.repositories.UserRepository;
import com.example.tinder.services.BlockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlockServiceImpl implements BlockService {

    private final BlockRepository blockRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    @Transactional
    public void createBlock(Block request) {
        if (Objects.equals(request.getIdUserAction(), request.getIdUserAffected())) {
            throw new InvalidException("Không thể tự block chính mình");
        }
        // Khoá cặp user trước mọi câu đọc khác: bấm block 2 lần cùng lúc thì request sau chờ request trước xong,
        // thấy bản ghi vừa tạo -> không tạo trùng
        userRepository.lockPair(request.getIdUserAction(), request.getIdUserAffected());
        if (!userRepository.existsById(request.getIdUserAffected())) {
            throw new InvalidException("User không tồn tại");
        }
        // Kiểm tra bằng câu đọc thường, không dùng UPDATE để dò: UPDATE không khớp dòng nào vẫn khoá khoảng trống
        // của index, nhiều người block cùng lúc sẽ chặn INSERT của nhau -> deadlock
        if (blockRepository.existsByIdUserActionAndIdUserAffected(request.getIdUserAction(), request.getIdUserAffected())) {
            // Đã từng block thì bật lại (mọi bản ghi, kể cả bản trùng cũ), tránh tạo bản ghi mới
            blockRepository.updateStatus(request.getIdUserAction(), request.getIdUserAffected(),
                    BlockStatus.BLOCKED, new Date());
        } else {
            request.setId(null);
            request.setStatus(BlockStatus.BLOCKED);
            request.setUpdatedAt(new Date());
            blockRepository.save(request);
        }
        notifyAfterCommit(request.getIdUserAction(), request.getIdUserAffected());
    }

    @Override
    @Transactional
    public void unBlock(Long idUserAction, Long idUserAffected) {
        userRepository.lockPair(idUserAction, idUserAffected);
        // Chưa chặn (hoặc đã bỏ chặn rồi, vd bấm 2 lần) thì báo không tìm thấy
        if (!blockRepository.existsByIdUserActionAndIdUserAffectedAndStatus(idUserAction, idUserAffected, BlockStatus.BLOCKED)) {
            throw new InvalidException(MessageConstants.NOT_FOUND);
        }
        // Bỏ chặn mọi bản ghi (nếu dữ liệu cũ bị trùng thì không còn bản nào sót lại ở trạng thái BLOCKED)
        if (blockRepository.updateStatus(idUserAction, idUserAffected, BlockStatus.UN_BLOCK, new Date()) == 0) {
            throw new InvalidException(MessageConstants.NOT_FOUND);
        }
        notifyAfterCommit(idUserAction, idUserAffected); // còn match thì cuộc trò chuyện hiện lại
    }

    /**
     * Chặn / bỏ chặn làm danh sách match, chat của cả 2 thay đổi: báo qua cùng kênh với bỏ match
     * "/user/{idUser}/queue/unmatches" để FE tải lại. Không cho biết lý do là bị chặn.
     */
    private void notifyAfterCommit(Long userA, Long userB) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    messagingTemplate.convertAndSend("/user/" + userA + "/queue/unmatches", Map.of("idUser", userB));
                    messagingTemplate.convertAndSend("/user/" + userB + "/queue/unmatches", Map.of("idUser", userA));
                } catch (RuntimeException e) {
                    log.warn("Gửi thông báo chặn / bỏ chặn {} - {} thất bại: {}", userA, userB, e.getMessage());
                }
            }
        });
    }

    @Override
    public Page<UserInfo> getAllBlockedPage(Long idUserLogin, Pageable pageable) {
        List<Block> blockList = blockRepository.getAllByIdUserActionAndStatus(idUserLogin, BlockStatus.BLOCKED);
        if (blockList.isEmpty()) {
            return Page.empty(pageable);
        }
        Set<Long> ids = blockList.stream().map(Block::getIdUserAffected).collect(Collectors.toSet());
        return userRepository.findAllByIdIn(pageable, ids);
    }
}
