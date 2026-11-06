package com.mango.agricultura.service;

import com.mango.agricultura.dto.ChatRequestDto;
import com.mango.agricultura.dto.ChatResponseDto;
import com.mango.agricultura.dto.HistorialChatDto;

import java.util.List;

/**
 * Chatbot híbrido: base de conocimiento local + IA externa opcional.
 */
public interface ChatbotService {

    ChatResponseDto responder(ChatRequestDto request);

    List<HistorialChatDto> historial();
}
