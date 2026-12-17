package com.example.tinder.config;

import com.example.tinder.common.UserStatus;
import com.example.tinder.constant.MessageConstants;
import com.example.tinder.models.Role;
import com.example.tinder.models.User;
import com.example.tinder.repositories.RoleRepository;
import com.example.tinder.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.HashSet;
import java.util.Set;

/**
 * Tạo dữ liệu mặc định khi chạy app lần đầu:
 * 2 role ADMIN / USER và tài khoản admin (admin / admin123).
 */
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;

    @Override
    public void run(String... args) {
        Role admin = getOrCreateRole(MessageConstants.ROLE_ADMIN);
        getOrCreateRole(MessageConstants.ROLE_USER);

        if (!userRepository.existsByUsername("admin")) {
            User user = new User();
            user.setUsername("admin");
            user.setPassword("admin123");
            user.setFullName("Administrator");
            user.setStatus(UserStatus.ACTIVE);
            user.setRoles(new HashSet<>(Set.of(admin)));
            userRepository.save(user);
        }
    }

    private Role getOrCreateRole(String name) {
        Role role = roleRepository.findByName(name);
        if (role == null) {
            role = new Role();
            role.setName(name);
            role.setCreatedAt(new Date());
            role = roleRepository.save(role);
        }
        return role;
    }
}
