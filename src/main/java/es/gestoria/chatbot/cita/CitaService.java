package es.gestoria.chatbot.cita;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.gestoria.chatbot.agenda.AgendaService;
import es.gestoria.chatbot.config.GestoriaProperties;
import es.gestoria.chatbot.config.GestoriaProperties.Gestora;
import es.gestoria.chatbot.correo.CorreoService;
import es.gestoria.chatbot.gestora.GestoraService;
import es.gestoria.chatbot.web.Errores.HuecoOcupado;
import es.gestoria.chatbot.web.Errores.NoEncontrado;
import es.gestoria.chatbot.web.dto.CitaRequest;
import es.gestoria.chatbot.web.dto.CitaResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;

@Service
public class CitaService {

    private final GestoriaProperties props;
    private final GestoraService gestoras;
    private final AgendaService agenda;
    private final CitaRepository citas;
    private final CorreoService correo;
    private final ObjectMapper json;

    public CitaService(GestoriaProperties props, GestoraService gestoras, AgendaService agenda,
                       CitaRepository citas, CorreoService correo, ObjectMapper json) {
        this.props = props;
        this.gestoras = gestoras;
        this.agenda = agenda;
        this.citas = citas;
        this.correo = correo;
        this.json = json;
    }

    public CitaResponse reservar(CitaRequest req) {
        Gestora g = gestoras.paraServicio(req.servicio());
        int dur = props.agenda().duracion(req.servicio());
        ZoneId z = props.agenda().zonaId();

        if (!agenda.esHuecoValido(g, req.servicio(), req.fecha(), req.hora(), req.urgente())) {
            throw new HuecoOcupado("Esa hora ya no está disponible");
        }
        Instant ini = req.fecha().atTime(req.hora()).atZone(z).toInstant();
        Instant fin = ini.plus(Duration.ofMinutes(dur));

        Cita c = new Cita(g.id(), req.servicio(), ini, fin, req.nombre().trim(), req.email().trim(), req.telefono().trim(),
                req.tarifa(), req.extras() == null ? null : String.join(" | ", req.extras()), aJson(req.respuestas()),
                req.urgente(), req.plazoDesconocido(), req.notaUrgencia(), req.consulta(),
                req.dudas() == null || req.dudas().isEmpty() ? null : String.join("\n", req.dudas()));
        try {
            // La restricción única (gestora, inicio) frena a dos clientes que reservan la misma hora a la vez
            citas.saveAndFlush(c);
        } catch (DataIntegrityViolationException e) {
            throw new HuecoOcupado("Esa hora ya no está disponible");
        }

        correo.avisarNuevaCita(c, g);
        correo.confirmarAlCliente(c, g);

        return new CitaResponse(c.getId(), g.nombre(), ini.atZone(z).toOffsetDateTime(), fin.atZone(z).toOffsetDateTime(),
                g.tieneVideollamada() ? g.videollamada() : null);
    }

    /** Dudas que el cliente escribe después de reservar: se guardan y se reenvían a la gestoría. */
    public void anadirDuda(UUID id, String texto) {
        Cita c = citas.findById(id).orElseThrow(() -> new NoEncontrado("Cita " + id));
        c.anadirDuda(texto.trim());
        citas.save(c);
        correo.avisarDuda(c, gestoras.porId(c.getGestora()), texto.trim());
    }

    public Cita paraCancelar(UUID id, String token) {
        Cita c = citas.findById(id).orElseThrow(() -> new NoEncontrado("La cita no existe o ya estaba cancelada"));
        if (token == null || !MessageDigest.isEqual(c.getTokenCancelacion().getBytes(StandardCharsets.UTF_8),
                token.getBytes(StandardCharsets.UTF_8))) {
            throw new NoEncontrado("La cita no existe o ya estaba cancelada");
        }
        return c;
    }

    /** Borra la cita (la hora vuelve a quedar libre) y avisa al cliente. */
    public Cita cancelar(UUID id, String token) {
        Cita c = paraCancelar(id, token);
        citas.delete(c);
        correo.avisarCancelacion(c);
        return c;
    }

    public String describir(Cita c) {
        return correo.asuntoCita(c) + " · " + c.getNombre() + " · "
                + java.time.format.DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'a las' HH:mm", java.util.Locale.forLanguageTag("es-ES"))
                    .format(c.getInicio().atZone(props.agenda().zonaId()));
    }

    private String aJson(Map<String, String> respuestas) {
        if (respuestas == null) return null;
        try {
            return json.writeValueAsString(respuestas);
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
