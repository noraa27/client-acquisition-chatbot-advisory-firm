package es.gestoria.chatbot.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DudaRequest(@NotBlank @Size(max = 500) String texto) {}
