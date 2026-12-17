package es.gestoria.chatbot.correo;

import es.gestoria.chatbot.cita.Cita;
import es.gestoria.chatbot.config.GestoriaProperties;
import es.gestoria.chatbot.config.GestoriaProperties.Gestora;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

/**
 * Correos de las citas. Si un envío falla, la cita sigue reservada y se deja constancia en el log:
 * así un problema puntual del servidor de correo no hace perder clientes.
 */
@Service
public class CorreoService {

    private static final Logger log = LoggerFactory.getLogger(CorreoService.class);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'a las' HH:mm", Locale.forLanguageTag("es-ES"));
    private static final DateTimeFormatter CORTA = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.forLanguageTag("es-ES"));

    private final JavaMailSender mail;
    private final GestoriaProperties props;

    public CorreoService(JavaMailSender mail, GestoriaProperties props) {
        this.mail = mail;
        this.props = props;
    }

    /** Aviso a la gestoría (y copia a la gestora) con la ficha completa, el .ics y el enlace para cancelar. */
    public void avisarNuevaCita(Cita c, Gestora g) {
        String asunto = (c.isUrgente() ? "URGENTE · " : "") + "Nueva cita: " + asuntoCita(c) + " · "
                + CORTA.format(c.getInicio().atZone(zona())) + " · " + c.getNombre();
        String cuerpo = "Nueva cita reservada desde el chatbot.\n\n"
                + "Gestora: " + g.nombre() + "\n"
                + "Cuándo: " + cuando(c) + "\n"
                + (g.tieneVideollamada() ? "Videollamada: " + g.videollamada() + "\n" : "Videollamada: enviar el enlace al cliente antes de la cita\n")
                + "\n" + ficha(c)
                + "\n---\nPara cancelar esta cita (se avisa al cliente por correo):\n"
                + props.urlPublica() + "/gestion/citas/" + c.getId() + "/cancelar?token=" + c.getTokenCancelacion() + "\n";
        enviar(props.emailGestoria(), copiaA(g), asunto, cuerpo, ics(c, g, ficha(c)));
    }

    /** Confirmación al cliente, con el .ics para que la añada a su calendario. */
    public void confirmarAlCliente(Cita c, Gestora g) {
        String cuerpo = "Hola, " + c.getNombre() + ":\n\n"
                + "Tu cita con " + props.nombre() + " está confirmada.\n\n"
                + "Cuándo: " + cuando(c) + "\n"
                + "Con: " + g.nombre() + "\n"
                + "Dónde: videollamada\n"
                + (g.tieneVideollamada()
                    ? "Enlace: " + g.videollamada() + "\n"
                    : "Te enviaremos el enlace de la videollamada antes de la cita.\n")
                + "\nTe adjuntamos la cita para que la añadas a tu calendario.\n"
                + "Si no puedes asistir, responde a este correo y te buscamos otra hora.\n\n"
                + "¡Hasta pronto!\n" + props.nombre() + "\n";
        String desc = "Videollamada con " + g.nombre() + " de " + props.nombre()
                + (g.tieneVideollamada() ? "\nEnlace: " + g.videollamada() : "");
        enviar(c.getEmail(), null, "Tu cita con " + props.nombre() + ": " + CORTA.format(c.getInicio().atZone(zona())), cuerpo,
                ics(c, g, desc));
    }

    /** Duda escrita por el cliente después de reservar. */
    public void avisarDuda(Cita c, Gestora g, String texto) {
        String cuerpo = c.getNombre() + " ha añadido una duda a su cita (" + cuando(c) + ", " + asuntoCita(c) + "):\n\n"
                + texto + "\n\nTodas sus dudas:\n" + c.getDudas() + "\n";
        enviar(props.emailGestoria(), copiaA(g), "Nueva duda de " + c.getNombre() + " · " + asuntoCita(c), cuerpo, null);
    }

    /** Aviso al cliente cuando la gestoría cancela desde el enlace del correo. */
    public void avisarCancelacion(Cita c) {
        String cuerpo = "Hola, " + c.getNombre() + ":\n\n"
                + "Tenemos que cancelar tu cita del " + cuando(c) + ".\n"
                + "Puedes reservar otra hora desde nuestro chat o respondiendo a este correo.\n\n"
                + "Disculpa las molestias.\n" + props.nombre() + "\n";
        enviar(c.getEmail(), null, "Cita cancelada · " + props.nombre(), cuerpo, null);
    }

    // ---------- internos ----------

    /** "Cita con <nombre de la gestoría> - Autónomo" */
    public String asuntoCita(Cita c) {
        return "Cita con " + props.nombre() + " - " + props.agenda().tipoGestion(c.getServicio());
    }

    private String ficha(Cita c) {
        StringBuilder sb = new StringBuilder();
        sb.append("Cliente: ").append(c.getNombre()).append("\n");
        sb.append("Teléfono: ").append(c.getTelefono()).append("\n");
        sb.append("Email: ").append(c.getEmail()).append("\n");
        sb.append("Gestión: ").append(props.agenda().tipoGestion(c.getServicio())).append("\n");
        if (c.getTarifa() != null) sb.append("Plan mostrado: ").append(c.getTarifa()).append("\n");
        if (c.getExtras() != null && !c.getExtras().isBlank()) sb.append("Extras: ").append(c.getExtras()).append("\n");
        if (c.isUrgente()) sb.append("URGENTE (plazo en menos de 7 días): ")
                .append(Optional.ofNullable(c.getNotaUrgencia()).orElse(c.getConsulta() != null ? "ver consulta" : "sin nota")).append("\n");
        if (c.isPlazoDesconocido()) sb.append("No sabe si tiene plazos cercanos: revisar en la cita\n");
        if (c.getConsulta() != null && !c.getConsulta().isBlank()) sb.append("\nConsulta del cliente:\n").append(c.getConsulta()).append("\n");
        if (c.getDudas() != null && !c.getDudas().isBlank()) sb.append("\nDudas del cliente:\n").append(c.getDudas()).append("\n");
        return sb.toString();
    }

    private byte[] ics(Cita c, Gestora g, String descripcion) {
        return Ics.evento(c.getId().toString(), c.getInicio(), c.getFin(), asuntoCita(c), descripcion,
                g.tieneVideollamada() ? g.videollamada() : "Videollamada");
    }

    private String cuando(Cita c) {
        return FECHA.format(c.getInicio().atZone(zona()));
    }

    private java.time.ZoneId zona() {
        return props.agenda().zonaId();
    }

    private String copiaA(Gestora g) {
        return g.email() != null && !g.email().equalsIgnoreCase(props.emailGestoria()) ? g.email() : null;
    }

    private void enviar(String para, String copia, String asunto, String cuerpo, byte[] ics) {
        try {
            MimeMessage m = mail.createMimeMessage();
            MimeMessageHelper h = new MimeMessageHelper(m, ics != null, "UTF-8");
            h.setFrom(props.remitente(), props.nombre());
            h.setTo(para);
            if (copia != null) h.setCc(copia);
            h.setSubject(asunto);
            h.setText(cuerpo, false);
            if (ics != null) h.addAttachment("cita.ics", new ByteArrayResource(ics), "text/calendar; charset=UTF-8; method=PUBLISH");
            mail.send(m);
        } catch (MailException | MessagingException | java.io.UnsupportedEncodingException e) {
            log.error("No se pudo enviar el correo «{}» a {}: {}", asunto, para, e.getMessage(), e);
        }
    }
}
