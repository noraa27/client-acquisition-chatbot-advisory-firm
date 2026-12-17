package es.gestitel.chatbot.web;

/** Excepciones de negocio; ApiExceptionHandler las traduce a códigos HTTP. */
public final class Errores {

    private Errores() {}

    /** 404 */
    public static class NoEncontrado extends RuntimeException {
        public NoEncontrado(String msg) { super(msg); }
    }

    /** 409: la hora ya no está libre (otra persona la cogió mientras tanto). */
    public static class HuecoOcupado extends RuntimeException {
        public HuecoOcupado(String msg) { super(msg); }
    }
}
