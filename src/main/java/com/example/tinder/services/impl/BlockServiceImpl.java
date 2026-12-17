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
    public void createBlock(Block request) {
        if (Objects.equals(request.getIdUserAction(), request.getIdUserAffected())) {
            throw new InvalidException("Không thể tự block chính mình");
        }
        request.setId(null);
        // Nếu đã từng block thì bật lại, tránh tạo bản ghi trùng
        Block block = blockRepository
                .findFirstByIdUserActionAndIdUserAffected(request.getIdUserAction(), request.getIdUserAffected())
                .orElse(request);
        block.setStatus(BlockStatus.BLOCKED);
        block.setUpdatedAt(new Date());
        blockRepository.save(block);
    }

    @Override
    public void unBlock(Long idUserAction, Long idUserAffected) {
        Block block = blockRepository.findFirstByIdUserActionAndIdUserAffected(idUserAction, idUserAffected)
                .orElseThrow(() -> new InvalidException(MessageConstants.NOT_FOUND));
        block.setStatus(BlockStatus.UN_BLOCK);
        block.setUpdatedAt(new Date());
        blockRepository.save(block);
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
