package com.example.tinder.services;

import com.example.tinder.common.UserStatus;
import com.example.tinder.dto.ChangePassword;
import com.example.tinder.dto.UserInfo;
import com.example.tinder.models.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {

    void createUser(User user);

    User findById(Long idUser);

    UserInfo changePassword(ChangePassword changePassword);

    UserInfo updateUser(Long idUser, User user);

    UserInfo login(String username, String password);

    void actionsUser(Long idUser, UserStatus action);

    Page<UserInfo> getAllUserPage(Pageable pageable, String searchText);

    Page<UserInfo> getAllUserByCondition(Pageable pageable, Long idUser);

    Page<UserInfo> getAllMatchPage(Pageable pageable, Long idUser);

    Page<UserInfo> getAllDropHeartPage(Pageable pageable, Long idUser);

    void checkAdmin(Long idUser);

    boolean isAdmin(Long idUser);

    void checkCanView(Long viewerId, Long targetId);
}
