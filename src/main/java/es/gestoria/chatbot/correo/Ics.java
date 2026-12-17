package es.gestoria.chatbot.correo;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Archivo de calendario (.ics) adjunto a los correos: con un clic, la gestoría y el cliente
 * añaden la cita a su calendario (Google, Outlook, Apple...), sin ninguna integración.
 */
final class Ics {

    private static final DateTimeFormatter UTC = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);

    private Ics() {}

    static byte[] evento(String uid, Instant inicio, Instant fin, String asunto, String descripcion, String lugar) {
        StringBuilder sb = new StringBuilder();
        linea(sb, "BEGIN:VCALENDAR");
        linea(sb, "VERSION:2.0");
        linea(sb, "PRODID:-//Gestoria//Chatbot//ES");
        linea(sb, "CALSCALE:GREGORIAN");
        linea(sb, "METHOD:PUBLISH");
        linea(sb, "BEGIN:VEVENT");
        linea(sb, "UID:" + uid + "@gestoria");
        linea(sb, "DTSTAMP:" + UTC.format(Instant.now()));
        linea(sb, "DTSTART:" + UTC.format(inicio));
        linea(sb, "DTEND:" + UTC.format(fin));
        linea(sb, "SUMMARY:" + texto(asunto));
        if (descripcion != null) linea(sb, "DESCRIPTION:" + texto(descripcion));
        if (lugar != null) linea(sb, "LOCATION:" + texto(lugar));
        linea(sb, "BEGIN:VALARM");
        linea(sb, "TRIGGER:-PT30M");
        linea(sb, "ACTION:DISPLAY");
        linea(sb, "DESCRIPTION:" + texto(asunto));
        linea(sb, "END:VALARM");
        linea(sb, "END:VEVENT");
        linea(sb, "END:VCALENDAR");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String texto(String s) {
        return s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\r", "").replace("\n", "\\n");
    }

    /** Las líneas de un .ics no deben pasar de 75 caracteres: las largas se parten con salto + espacio. */
    private static void linea(StringBuilder sb, String l) {
        int max = 73;
        while (l.length() > max) {
            sb.append(l, 0, max).append("\r\n ");
            l = l.substring(max);
        }
        sb.append(l).append("\r\n");
    }
}
