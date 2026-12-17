package es.gestitel.chatbot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "gestitel")
public record GestitelProperties(
        String nombre,
        String urlPublica,
        List<String> corsOrigins,
        String emailGestoria,
        String remitente,
        List<Gestora> gestoras,
        Agenda agenda) {

    /** Una gestora: qué tipos de gestión lleva, su sala de videollamada y sus días de descanso. */
    public record Gestora(
            String id,
            String nombre,
            String email,
            List<String> servicios,
            String videollamada,
            List<String> descansos) {

        public boolean atiende(String servicio) {
            return servicios != null && servicios.contains(servicio);
        }

        /** Descansos como "2026-12-14" o "2026-12-14/2026-12-18" (ambos días incluidos). */
        public boolean descansa(LocalDate d) {
            if (descansos == null) return false;
            for (String r : descansos) {
                String[] p = r.trim().split("/");
                LocalDate ini = LocalDate.parse(p[0].trim());
                LocalDate fin = p.length > 1 ? LocalDate.parse(p[1].trim()) : ini;
                if (!d.isBefore(ini) && !d.isAfter(fin)) return true;
            }
            return false;
        }

        public boolean tieneVideollamada() {
            return videollamada != null && !videollamada.isBlank();
        }
    }

    public record Agenda(
            String zona,
            int diasVisibles,
            int antelacionHoras,
            int antelacionUrgenteHoras,
            int diasUrgente,          // urgente: solo se ofrecen días hasta hoy + diasUrgente
            Map<DayOfWeek, List<String>> horario,
            Map<String, Integer> duraciones,
            Map<String, String> tiposGestion,
            List<String> festivos) {

        public ZoneId zonaId() {
            return ZoneId.of(zona);
        }

        public boolean esFestivo(LocalDate d) {
            return festivos != null && festivos.contains(d.toString());
        }

        /** Franjas de un día, p. ej. ["09:00-14:00"] → [[09:00, 14:00]]. Vacío si ese día no se trabaja. */
        public List<LocalTime[]> franjas(DayOfWeek dia) {
            return horario.getOrDefault(dia, List.of()).stream()
                    .map(f -> f.split("-"))
                    .map(p -> new LocalTime[]{LocalTime.parse(p[0].trim()), LocalTime.parse(p[1].trim())})
                    .toList();
        }

        public int duracion(String servicio) {
            Integer d = duraciones.get(servicio);
            if (d == null) throw new IllegalArgumentException("Servicio desconocido: " + servicio);
            return d;
        }

        public String tipoGestion(String servicio) {
            return tiposGestion.getOrDefault(servicio, servicio);
        }
    }
}
