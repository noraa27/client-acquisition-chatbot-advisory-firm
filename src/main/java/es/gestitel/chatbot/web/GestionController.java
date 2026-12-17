package es.gestitel.chatbot.web;

import es.gestitel.chatbot.cita.Cita;
import es.gestitel.chatbot.cita.CitaService;
import es.gestitel.chatbot.web.Errores.NoEncontrado;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Enlace "Cancelar esta cita" del correo que recibe la gestoría.
 * GET solo muestra un botón de confirmación: los antivirus del correo abren los enlaces
 * automáticamente y no deben poder cancelar nada. La cancelación real es el POST.
 */
@RestController
@RequestMapping("/gestion/citas/{id}/cancelar")
public class GestionController {

    private final CitaService citas;

    public GestionController(CitaService citas) {
        this.citas = citas;
    }

    @GetMapping
    public ResponseEntity<String> confirmar(@PathVariable UUID id, @RequestParam String token) {
        try {
            Cita c = citas.paraCancelar(id, token);
            return html(HttpStatus.OK, "<p>¿Cancelar esta cita?</p><p><b>" + esc(citas.describir(c)) + "</b></p>"
                    + "<p>Se avisará al cliente por correo y la hora volverá a quedar libre.</p>"
                    + "<form method=post><input type=hidden name=token value=\"" + esc(token) + "\">"
                    + "<button style=\"font:inherit;padding:10px 18px\">Sí, cancelar la cita</button></form>");
        } catch (NoEncontrado e) {
            return html(HttpStatus.NOT_FOUND, "<p>Esta cita no existe o ya estaba cancelada.</p>");
        }
    }

    @PostMapping
    public ResponseEntity<String> cancelar(@PathVariable UUID id, @RequestParam String token) {
        try {
            Cita c = citas.cancelar(id, token);
            return html(HttpStatus.OK, "<p>Cita cancelada: " + esc(citas.describir(c)) + "</p><p>Hemos avisado al cliente por correo.</p>");
        } catch (NoEncontrado e) {
            return html(HttpStatus.NOT_FOUND, "<p>Esta cita no existe o ya estaba cancelada.</p>");
        }
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static ResponseEntity<String> html(HttpStatus status, String cuerpo) {
        return ResponseEntity.status(status)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
                .header("Referrer-Policy", "no-referrer")
                .body("<!DOCTYPE html><meta charset=utf-8><meta name=viewport content=\"width=device-width\"><title>Gestitel · Citas</title>"
                        + "<div style=\"font:17px/1.5 system-ui;max-width:560px;margin:12vh auto;padding:0 16px\">" + cuerpo + "</div>");
    }
}
