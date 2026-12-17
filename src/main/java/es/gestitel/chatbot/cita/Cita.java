package es.gestitel.chatbot.cita;

import jakarta.persistence.*;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Entity
@Table(name = "cita")
public class Cita {

    private static final SecureRandom RANDOM = new SecureRandom();

    @Id
    private UUID id;

    /** id de la gestora en application.yml */
    private String gestora;

    private String servicio;
    private Instant inicio;
    private Instant fin;
    private String nombre;
    private String email;
    private String telefono;
    private String tarifa;
    private String extras;

    @Column(name = "respuestas_json")
    private String respuestasJson;

    private boolean urgente;

    @Column(name = "plazo_desconocido")
    private boolean plazoDesconocido;

    @Column(name = "nota_urgencia")
    private String notaUrgencia;

    private String consulta;
    private String dudas;

    @Column(name = "token_cancelacion")
    private String tokenCancelacion;

    @Column(name = "creada_en", insertable = false, updatable = false)
    private Instant creadaEn;

    protected Cita() {}

    public Cita(String gestora, String servicio, Instant inicio, Instant fin,
                String nombre, String email, String telefono, String tarifa, String extras, String respuestasJson,
                boolean urgente, boolean plazoDesconocido, String notaUrgencia, String consulta, String dudas) {
        this.id = UUID.randomUUID();
        this.gestora = gestora;
        this.servicio = servicio;
        this.inicio = inicio;
        this.fin = fin;
        this.nombre = nombre;
        this.email = email;
        this.telefono = telefono;
        this.tarifa = tarifa;
        this.extras = extras;
        this.respuestasJson = respuestasJson;
        this.urgente = urgente;
        this.plazoDesconocido = plazoDesconocido;
        this.notaUrgencia = notaUrgencia;
        this.consulta = consulta;
        this.dudas = dudas;
        byte[] b = new byte[24];
        RANDOM.nextBytes(b);
        this.tokenCancelacion = HexFormat.of().formatHex(b);
    }

    public void anadirDuda(String texto) {
        this.dudas = (dudas == null || dudas.isBlank()) ? texto : dudas + "\n" + texto;
    }

    public UUID getId() { return id; }
    public String getGestora() { return gestora; }
    public String getServicio() { return servicio; }
    public Instant getInicio() { return inicio; }
    public Instant getFin() { return fin; }
    public String getNombre() { return nombre; }
    public String getEmail() { return email; }
    public String getTelefono() { return telefono; }
    public String getTarifa() { return tarifa; }
    public String getExtras() { return extras; }
    public boolean isUrgente() { return urgente; }
    public boolean isPlazoDesconocido() { return plazoDesconocido; }
    public String getNotaUrgencia() { return notaUrgencia; }
    public String getConsulta() { return consulta; }
    public String getDudas() { return dudas; }
    public String getTokenCancelacion() { return tokenCancelacion; }
}
