package com.example.tinder.services;

import com.example.tinder.dto.UserInfo;
import com.example.tinder.models.Block;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface BlockService {

    void createBlock(Block block);

    void unBlock(Long idUserAction, Long idUserAffected);

    Page<UserInfo> getAllBlockedPage(Long idUserLogin, Pageable pageable);
}
