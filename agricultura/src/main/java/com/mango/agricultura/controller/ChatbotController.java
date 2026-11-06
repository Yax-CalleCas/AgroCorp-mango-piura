package com.mango.agricultura.controller;

import com.mango.agricultura.dto.ChatRequestDto;
import com.mango.agricultura.dto.ChatResponseDto;
import com.mango.agricultura.dto.HistorialChatDto;
import com.mango.agricultura.service.ChatbotService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Chatbot agrícola híbrido.
 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatbotController {

    private final ChatbotService chatbotService;

    /** Responde una consulta agronómica y guarda el intercambio en el historial. */
    @PostMapping
    public ResponseEntity<ChatResponseDto> responder(@Valid @RequestBody ChatRequestDto request) {
        return ResponseEntity.ok(chatbotService.responder(request));
    }

    /** Historial de consultas del usuario autenticado. */
    @GetMapping("/historial")
    public ResponseEntity<List<HistorialChatDto>> historial() {
        return ResponseEntity.ok(chatbotService.historial());
    }
}
