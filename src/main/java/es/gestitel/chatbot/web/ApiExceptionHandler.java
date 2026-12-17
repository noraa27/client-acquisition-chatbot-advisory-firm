package es.gestitel.chatbot.web;

import es.gestitel.chatbot.web.Errores.HuecoOcupado;
import es.gestitel.chatbot.web.Errores.NoEncontrado;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.Map;

/** Respuestas de error de la API con un código que el chat entiende: {"error":"HUECO_OCUPADO","mensaje":"..."} */
@RestControllerAdvice(assignableTypes = CitasController.class)
public class ApiExceptionHandler {

    @ExceptionHandler(HuecoOcupado.class)
    ResponseEntity<Map<String, String>> ocupado(HuecoOcupado e) {
        return error(HttpStatus.CONFLICT, "HUECO_OCUPADO", e.getMessage());
    }

    @ExceptionHandler(NoEncontrado.class)
    ResponseEntity<Map<String, String>> noEncontrado(NoEncontrado e) {
        return error(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", e.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HandlerMethodValidationException.class,
            ConstraintViolationException.class, HttpMessageNotReadableException.class, IllegalArgumentException.class})
    ResponseEntity<Map<String, String>> invalido(Exception e) {
        return error(HttpStatus.BAD_REQUEST, "DATOS_NO_VALIDOS", "Revisa los datos enviados");
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, String codigo, String mensaje) {
        return ResponseEntity.status(status).body(Map.of("error", codigo, "mensaje", mensaje));
    }
}
