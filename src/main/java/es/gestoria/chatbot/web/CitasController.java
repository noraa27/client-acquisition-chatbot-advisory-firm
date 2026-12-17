package es.gestoria.chatbot.web;

import es.gestoria.chatbot.agenda.AgendaService;
import es.gestoria.chatbot.cita.CitaService;
import es.gestoria.chatbot.web.dto.CitaRequest;
import es.gestoria.chatbot.web.dto.CitaResponse;
import es.gestoria.chatbot.web.dto.DudaRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** API pública que usa el chat. */
@RestController
@RequestMapping("/api")
@Validated
public class CitasController {

    private final AgendaService agenda;
    private final CitaService citas;

    public CitasController(AgendaService agenda, CitaService citas) {
        this.agenda = agenda;
        this.citas = citas;
    }

    /** GET /api/huecos?servicio=aut&urgente=false */
    @GetMapping("/huecos")
    public AgendaService.Huecos huecos(@RequestParam @Pattern(regexp = "[a-z]{2,20}") String servicio,
                                       @RequestParam(defaultValue = "false") boolean urgente) {
        return agenda.huecos(servicio, urgente);
    }

    /** POST /api/citas → 201 con el id de la cita y el enlace de Meet; 409 si la hora ya no está libre. */
    @PostMapping("/citas")
    @ResponseStatus(HttpStatus.CREATED)
    public CitaResponse reservar(@Valid @RequestBody CitaRequest req) {
        return citas.reservar(req);
    }

    /** POST /api/citas/{id}/dudas → 204. Dudas que el cliente escribe después de reservar. */
    @PostMapping("/citas/{id}/dudas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void duda(@PathVariable UUID id, @Valid @RequestBody DudaRequest req) {
        citas.anadirDuda(id, req.texto());
    }
}
