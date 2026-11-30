package com.mango.agricultura.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del chatbot híbrido (prefijo app.chatbot).
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.chatbot")
public class ChatbotProperties {

    private Ai ai = new Ai();

    @Getter
    @Setter
    public static class Ai {

        /** Si es false se usa solo la base de conocimiento y el fallback guiado. */
        private boolean enabled = false;

        private String baseUrl = "https://api.openai.com/v1";

        private String model = "gpt-4o-mini";

        private String apiKey = "";

        private int maxTokens = 350;

        private int timeoutSeconds = 20;
    }
}
