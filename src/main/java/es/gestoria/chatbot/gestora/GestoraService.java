package es.gestoria.chatbot.gestora;

import es.gestoria.chatbot.config.GestoriaProperties;
import es.gestoria.chatbot.config.GestoriaProperties.Gestora;
import es.gestoria.chatbot.web.Errores.NoEncontrado;
import org.springframework.stereotype.Service;

@Service
public class GestoraService {

    private final GestoriaProperties props;

    public GestoraService(GestoriaProperties props) {
        this.props = props;
    }

    /** Reparto por tipo de gestión: la gestora que lleva ese servicio. */
    public Gestora paraServicio(String servicio) {
        return props.gestoras().stream()
                .filter(g -> g.atiende(servicio))
                .findFirst()
                .orElseThrow(() -> new NoEncontrado("Ninguna gestora lleva el servicio " + servicio));
    }

    public Gestora porId(String id) {
        return props.gestoras().stream()
                .filter(g -> g.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new NoEncontrado("Gestora " + id));
    }
}
