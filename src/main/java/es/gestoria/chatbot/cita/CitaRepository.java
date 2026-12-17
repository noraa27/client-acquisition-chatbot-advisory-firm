package es.gestoria.chatbot.cita;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface CitaRepository extends JpaRepository<Cita, UUID> {

    /** Citas de una gestora que se solapan con [desde, hasta). */
    @Query("select c from Cita c where c.gestora = :gestora and c.inicio < :hasta and c.fin > :desde")
    List<Cita> solapadas(@Param("gestora") String gestora, @Param("desde") Instant desde, @Param("hasta") Instant hasta);
}
