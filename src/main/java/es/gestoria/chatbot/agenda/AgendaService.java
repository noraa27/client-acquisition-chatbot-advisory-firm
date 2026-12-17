package es.gestoria.chatbot.agenda;

import es.gestoria.chatbot.cita.Cita;
import es.gestoria.chatbot.cita.CitaRepository;
import es.gestoria.chatbot.config.GestoriaProperties;
import es.gestoria.chatbot.config.GestoriaProperties.Gestora;
import es.gestoria.chatbot.gestora.GestoraService;
import org.springframework.stereotype.Service;

import java.time.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Huecos que ve el cliente: horario de la gestoría − festivos − descansos de la gestora − citas ya reservadas.
 * Todo sale de application.yml y de la tabla cita; no se consulta ningún calendario externo.
 */
@Service
public class AgendaService {

    /** Hasta dónde se mira como máximo para encontrar los días reservables. */
    private static final int VENTANA_DIAS = 60;

    public enum Estado { LIBRE, FESTIVO, DESCANSO }

    public record Dia(LocalDate fecha, Estado estado, List<String> horas) {}

    public record Huecos(String gestora, int duracion, List<Dia> dias) {}

    private final GestoriaProperties.Agenda agenda;
    private final GestoraService gestoras;
    private final CitaRepository citas;

    public AgendaService(GestoriaProperties props, GestoraService gestoras, CitaRepository citas) {
        this.agenda = props.agenda();
        this.gestoras = gestoras;
        this.citas = citas;
    }

    public Huecos huecos(String servicio, boolean urgente) {
        Gestora g = gestoras.paraServicio(servicio);   // reparto por tipo de gestión
        int dur = agenda.duracion(servicio);
        LocalDate hoy = LocalDate.now(agenda.zonaId());
        // Urgente (plazo en menos de 7 días): más allá de ese margen ya no llegaría a tiempo
        LocalDate hasta = hoy.plusDays(urgente ? agenda.diasUrgente() : VENTANA_DIAS);

        List<Cita> reservadas = citas.solapadas(g.id(), inicioDia(hoy), inicioDia(hasta.plusDays(1)));
        Instant limite = limite(urgente);

        List<Dia> dias = new ArrayList<>();
        int reservables = 0;
        for (LocalDate d = hoy; !d.isAfter(hasta) && reservables < agenda.diasVisibles(); d = d.plusDays(1)) {
            List<LocalTime[]> franjas = agenda.franjas(d.getDayOfWeek());
            if (franjas.isEmpty()) continue;                       // fin de semana: no se muestra
            if (agenda.esFestivo(d)) {
                if (!dias.isEmpty()) dias.add(new Dia(d, Estado.FESTIVO, List.of()));
                continue;
            }
            if (g.descansa(d)) {
                dias.add(new Dia(d, Estado.DESCANSO, List.of()));
                continue;
            }
            List<String> horas = horasLibres(d, franjas, dur, limite, reservadas);
            if (!horas.isEmpty()) {
                dias.add(new Dia(d, Estado.LIBRE, horas));
                reservables++;
            }
        }
        return new Huecos(g.nombre(), dur, dias);
    }

    /** Se vuelve a comprobar justo antes de reservar: el hueco puede haberse ocupado desde que el cliente lo vio. */
    public boolean esHuecoValido(Gestora g, String servicio, LocalDate fecha, LocalTime hora, boolean urgente) {
        List<LocalTime[]> franjas = agenda.franjas(fecha.getDayOfWeek());
        if (franjas.isEmpty() || agenda.esFestivo(fecha) || g.descansa(fecha)) return false;
        if (urgente && fecha.isAfter(LocalDate.now(agenda.zonaId()).plusDays(agenda.diasUrgente()))) return false;
        List<Cita> reservadas = citas.solapadas(g.id(), inicioDia(fecha), inicioDia(fecha.plusDays(1)));
        return horasLibres(fecha, franjas, agenda.duracion(servicio), limite(urgente), reservadas)
                .contains(hora.toString());
    }

    private List<String> horasLibres(LocalDate d, List<LocalTime[]> franjas, int dur, Instant limite, List<Cita> reservadas) {
        List<String> horas = new ArrayList<>();
        for (LocalTime[] f : franjas) {
            for (LocalTime t = f[0]; !t.plusMinutes(dur).isAfter(f[1]); t = t.plusMinutes(dur)) {
                Instant ini = d.atTime(t).atZone(agenda.zonaId()).toInstant();
                Instant fin = ini.plus(Duration.ofMinutes(dur));
                if (ini.isBefore(limite)) continue;
                if (reservadas.stream().anyMatch(c -> ini.isBefore(c.getFin()) && c.getInicio().isBefore(fin))) continue;
                horas.add(t.toString());   // "09:30"
            }
        }
        return horas;
    }

    private Instant limite(boolean urgente) {
        return Instant.now().plus(Duration.ofHours(urgente ? agenda.antelacionUrgenteHoras() : agenda.antelacionHoras()));
    }

    private Instant inicioDia(LocalDate d) {
        return d.atStartOfDay(agenda.zonaId()).toInstant();
    }
}
