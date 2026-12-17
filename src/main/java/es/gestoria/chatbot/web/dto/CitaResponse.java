package es.gestoria.chatbot.web.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/** enlaceVideollamada es null si la gestora no tiene sala fija configurada. */
public record CitaResponse(UUID id, String gestora, OffsetDateTime inicio, OffsetDateTime fin, String enlaceVideollamada) {}
