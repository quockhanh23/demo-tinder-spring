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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BlockServiceImpl implements BlockService {

    private final BlockRepository blockRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public void createBlock(Block request) {
        if (Objects.equals(request.getIdUserAction(), request.getIdUserAffected())) {
            throw new InvalidException("Không thể tự block chính mình");
        }
        if (!userRepository.existsById(request.getIdUserAffected())) {
            throw new InvalidException("User không tồn tại");
        }
        // Khoá cặp user: bấm block 2 lần cùng lúc thì request sau chờ request trước xong,
        // thấy bản ghi vừa tạo -> không tạo trùng
        userRepository.lockPair(request.getIdUserAction(), request.getIdUserAffected());
        // Nếu đã từng block thì bật lại (mọi bản ghi, kể cả bản trùng cũ), tránh tạo bản ghi mới
        int updated = blockRepository.updateStatus(request.getIdUserAction(), request.getIdUserAffected(),
                BlockStatus.BLOCKED, new Date());
        if (updated == 0) {
            request.setId(null);
            request.setStatus(BlockStatus.BLOCKED);
            request.setUpdatedAt(new Date());
            blockRepository.save(request);
        }
    }

    @Override
    @Transactional
    public void unBlock(Long idUserAction, Long idUserAffected) {
        userRepository.lockPair(idUserAction, idUserAffected);
        // Bỏ chặn mọi bản ghi (nếu dữ liệu cũ bị trùng thì không còn bản nào sót lại ở trạng thái BLOCKED)
        if (blockRepository.updateStatus(idUserAction, idUserAffected, BlockStatus.UN_BLOCK, new Date()) == 0) {
            throw new InvalidException(MessageConstants.NOT_FOUND);
        }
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
