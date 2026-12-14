package com.mango.agricultura.service.impl;

import com.mango.agricultura.config.ChatbotProperties;
import com.mango.agricultura.dto.ChatRequestDto;
import com.mango.agricultura.dto.ChatResponseDto;
import com.mango.agricultura.dto.HistorialChatDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.mapper.ChatMapper;
import com.mango.agricultura.model.HistorialChat;
import com.mango.agricultura.model.PlagaEnfermedad;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.HistorialChatRepository;
import com.mango.agricultura.repository.PlagaEnfermedadRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.security.SecurityUtils;
import com.mango.agricultura.service.ChatbotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.Normalizer;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Chatbot híbrido.
 *
 * Estrategia:
 *  1. Base de conocimiento local: busca la plaga/enfermedad cuyo nombre o síntomas
 *     aparezcan en el mensaje. Si hay coincidencia responde con dosis exactas de BD
 *     y NO consume tokens de IA (tokenConsumo = 0).
 *  2. IA externa opcional (cualquier API compatible con OpenAI, configurable).
 *  3. Fallback guiado cuando la IA está deshabilitada o falla.
 *
 * Todo intercambio se persiste en historial_chat para auditoría y contexto.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ChatbotServiceImpl implements ChatbotService {

    private final PlagaEnfermedadRepository plagaRepository;
    private final ProductoQuimicoRepository productoRepository;
    private final HistorialChatRepository historialRepository;
    private final UsuarioRepository usuarioRepository;
    private final ChatMapper chatMapper;
    private final ChatbotProperties properties;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public ChatResponseDto responder(ChatRequestDto request) {
        String mensaje = request.getMensaje().trim();

        ChatResponseDto respuesta = buscarEnBaseConocimiento(mensaje)
                .orElseGet(() -> responderConIaOFallback(mensaje));

        guardarHistorial(mensaje, respuesta);
        return respuesta;
    }

    @Override
    @Transactional(readOnly = true)
    public List<HistorialChatDto> historial() {
        Integer usuarioId = SecurityUtils.getUsuarioId();
        if (usuarioId == null) {
            throw new BusinessException("No hay un usuario autenticado", HttpStatus.UNAUTHORIZED);
        }
        return historialRepository.findByClienteIdOrderByFechaConsultaDesc(usuarioId)
                .stream()
                .map(chatMapper::toDto)
                .toList();
    }

    // ------------------------------------------------------------------
    // 1. Base de conocimiento
    // ------------------------------------------------------------------

    private Optional<ChatResponseDto> buscarEnBaseConocimiento(String mensaje) {
        String normalizado = normalizar(mensaje);
        List<PlagaEnfermedad> plagas = plagaRepository.findAll();

        PlagaEnfermedad coincidencia = null;
        int mejorPuntaje = 0;

        for (PlagaEnfermedad plaga : plagas) {
            int puntaje = puntajeCoincidencia(normalizado, plaga);
            // Umbral mínimo para evitar falsos positivos por palabras sueltas.
            if (puntaje > mejorPuntaje && puntaje >= 4) {
                mejorPuntaje = puntaje;
                coincidencia = plaga;
            }
        }

        if (coincidencia == null) {
            return Optional.empty();
        }

        List<ProductoQuimico> productos = productoRepository.findByPlagaId(coincidencia.getId());

        List<ChatResponseDto.ProductoRecomendado> recomendados = productos.stream()
                .map(p -> ChatResponseDto.ProductoRecomendado.builder()
                        .id(p.getId())
                        .nombre(p.getNombre())
                        .dosisRecomendada(p.getDosisRecomendada())
                        .tipo(p.getTipo())
                        .build())
                .toList();

        StringBuilder texto = new StringBuilder();
        texto.append("Detecté una consulta sobre ").append(coincidencia.getNombre())
                .append(" (").append(coincidencia.getTipo()).append(").\n\n");

        if (coincidencia.getSintomasDescripcion() != null) {
            texto.append("Síntomas característicos: ")
                    .append(coincidencia.getSintomasDescripcion()).append("\n\n");
        }

        if (recomendados.isEmpty()) {
            texto.append("Aún no tenemos productos registrados para este problema. ")
                    .append("Consulte con un agrónomo antes de aplicar cualquier tratamiento.");
        } else {
            texto.append("Tratamientos recomendados:\n");
            for (ChatResponseDto.ProductoRecomendado p : recomendados) {
                texto.append("• ").append(p.getNombre());
                if (p.getTipo() != null) {
                    texto.append(" [").append(p.getTipo()).append("]");
                }
                if (p.getDosisRecomendada() != null) {
                    texto.append(" — Dosis: ").append(p.getDosisRecomendada());
                }
                texto.append("\n");
            }
            texto.append("\nAplique siguiendo la dosis indicada y respete el periodo de carencia.");
        }

        return Optional.of(ChatResponseDto.builder()
                .respuesta(texto.toString().trim())
                .fuente("BD_PREDEFINIDA")
                .temaDetectado(coincidencia.getNombre())
                .confianza(1.0)
                .cita("Base AgroCorp — " + coincidencia.getNombre())
                .productos(recomendados)
                .tokensConsumidos(0)
                .fechaConsulta(LocalDateTime.now())
                .build());
    }

    /**
     * Puntúa la coincidencia: el nombre completo pesa más que las palabras sueltas
     * y los síntomas aportan contexto adicional.
     */
    private int puntajeCoincidencia(String mensajeNormalizado, PlagaEnfermedad plaga) {
        String nombre = normalizar(plaga.getNombre());
        int puntaje = 0;

        if (!nombre.isBlank() && mensajeNormalizado.contains(nombre)) {
            puntaje += 10;
        }

        for (String palabra : nombre.split("\\s+")) {
            if (palabra.length() >= 4 && mensajeNormalizado.contains(palabra)) {
                puntaje += 3;
            }
        }

        if (plaga.getSintomasDescripcion() != null) {
            String sintomas = normalizar(plaga.getSintomasDescripcion());
            for (String palabra : sintomas.split("\\s+")) {
                if (palabra.length() >= 6 && mensajeNormalizado.contains(palabra)) {
                    puntaje += 1;
                }
            }
        }

        return puntaje;
    }

    // ------------------------------------------------------------------
    // 2. IA externa / 3. Fallback
    // ------------------------------------------------------------------

    private ChatResponseDto responderConIaOFallback(String mensaje) {
        ChatbotProperties.Ai ai = properties.getAi();

        if (ai.isEnabled() && ai.getApiKey() != null && !ai.getApiKey().isBlank()) {
            try {
                return llamarIaExterna(mensaje, ai);
            } catch (Exception ex) {
                log.warn("Fallo la consulta a la IA externa, se usa fallback guiado: {}", ex.getMessage());
            }
        }

        return respuestaGuiada(mensaje);
    }

    private ChatResponseDto llamarIaExterna(String mensaje, ChatbotProperties.Ai ai) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", ai.getModel());
        body.put("max_tokens", ai.getMaxTokens());
        body.put("temperature", 0.3);
        body.put("messages", List.of(
                Map.of("role", "system", "content",
                        "Eres un agrónomo experto en cultivo de mango (variedades Kent, Edward y Haden). "
                                + "Responde en español, de forma breve y práctica. Incluye dosis solo si "
                                + "estás seguro; si no, recomienda consultar a un especialista."),
                Map.of("role", "user", "content", mensaje)));

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(ai.getTimeoutSeconds()))
                .build();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(ai.getBaseUrl().replaceAll("/+$", "") + "/chat/completions"))
                .timeout(Duration.ofSeconds(ai.getTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + ai.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("La IA respondió con estado HTTP " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        String contenido = root.path("choices").path(0).path("message").path("content").asString("");
        int tokens = root.path("usage").path("total_tokens").asInt(0);

        if (contenido.isBlank()) {
            throw new IllegalStateException("La IA devolvió una respuesta vacía");
        }

        return ChatResponseDto.builder()
                .respuesta(contenido.trim())
                .fuente("IA_EXTERNA")
                .tokensConsumidos(tokens)
                .fechaConsulta(LocalDateTime.now())
                .build();
    }

    private ChatResponseDto respuestaGuiada(String mensaje) {
        List<PlagaEnfermedad> temas = plagaRepository.findAll();

        StringBuilder texto = new StringBuilder();
        texto.append("No encontré una respuesta exacta para: \"").append(mensaje).append("\".\n\n");
        texto.append("Puedo ayudarte con estos temas registrados:\n");

        List<String> nombres = new ArrayList<>();
        for (PlagaEnfermedad tema : temas) {
            if (nombres.size() < 8) {
                nombres.add("• " + tema.getNombre() + " (" + tema.getTipo() + ")");
            }
        }

        if (nombres.isEmpty()) {
            texto.append("Aún no hay plagas o enfermedades cargadas en el sistema.\n");
        } else {
            nombres.forEach(n -> texto.append(n).append("\n"));
        }

        texto.append("\nIntenta mencionar el nombre de la plaga, la variedad de mango ")
                .append("(Kent, Edward o Haden) o la etapa del cultivo. ");

        return ChatResponseDto.builder()
                .respuesta(texto.toString().trim())
                .fuente("FALLBACK_GUIADO")
                .confianza(0.0)
                .tokensConsumidos(0)
                .fechaConsulta(LocalDateTime.now())
                .build();
    }

    // ------------------------------------------------------------------
    // Persistencia
    // ------------------------------------------------------------------

    private void guardarHistorial(String mensaje, ChatResponseDto respuesta) {
        Integer usuarioId = SecurityUtils.getUsuarioId();
        if (usuarioId == null) {
            return;
        }
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null) {
            return;
        }

        HistorialChat historial = HistorialChat.builder()
                .cliente(usuario)
                .mensajeUsuario(mensaje)
                .respuestaIa(respuesta.getRespuesta())
                .fuente(respuesta.getFuente())
                .temaDetectado(respuesta.getTemaDetectado())
                .confianza(respuesta.getConfianza())
                .cita(respuesta.getCita())
                .tokenConsumo(respuesta.getTokensConsumidos() == null ? 0 : respuesta.getTokensConsumidos())
                .build();

        historialRepository.save(historial);
    }

    /** Minúsculas, sin tildes y con espacios simples para comparar texto. */
    private String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase().replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
