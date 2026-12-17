package es.gestitel.chatbot.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/** Lo que envía el chat al confirmar la cita. */
public record CitaRequest(
        @NotBlank @Size(max = 20) String servicio,
        @NotNull LocalDate fecha,                                 // "2026-12-09"
        @NotNull @JsonFormat(pattern = "HH:mm") LocalTime hora,   // "10:30"
        boolean urgente,
        boolean plazoDesconocido,
        @Size(max = 500) String notaUrgencia,
        @Size(max = 1000) String consulta,                        // "Otra cosa": lo que el cliente cuenta de su caso
        @Size(max = 200) String tarifa,
        @Size(max = 5) List<@Size(max = 200) String> extras,
        @Size(max = 20) Map<String, @Size(max = 100) String> respuestas,
        @Size(max = 20) List<@Size(max = 500) String> dudas,
        @NotBlank @Size(max = 120) String nombre,
        @NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Pattern(regexp = "[+\\d\\s]{9,20}") String telefono,
        @AssertTrue(message = "Hace falta el consentimiento de privacidad") boolean consentimiento) {}
