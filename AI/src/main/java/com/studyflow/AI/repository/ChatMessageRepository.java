package com.studyflow.AI.repository;

import com.studyflow.AI.chat.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatMessageRepository
        extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findAllBySessionId(Long sessionId);

    List<ChatMessage> findAllBySessionIdOrderByIdAsc(Long sessionId);

    List<ChatMessage> findTop10BySessionIdOrderByIdDesc(Long sessionId);
}