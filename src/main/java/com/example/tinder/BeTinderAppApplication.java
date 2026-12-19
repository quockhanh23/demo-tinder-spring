package com.example.tinder;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // chạy job dọn token hết hạn (AuthService)
public class BeTinderAppApplication {

    public static void main(String[] args) {
        SpringApplication.run(BeTinderAppApplication.class, args);
    }
}
