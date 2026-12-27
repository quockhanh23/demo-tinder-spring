package com.example.tinder.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

@Entity
@Table(indexes = {
        @Index(name = "idx_chat_conversation", columnList = "id_conversation")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Date createdAt = new Date();
    private Date updatedAt;
    @Column(length = 20)
    private String status;
    @Column(length = 500)
    private String content;
    @NotNull
    private Long idConversation;
    // Người gửi tin nhắn
    private Long senderId;
}
