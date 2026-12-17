package es.gestitel.chatbot.correo;

import jakarta.mail.Address;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * "dev" profile only: instead of sending emails, prints them in the console.
 * Because this bean exists, Spring Boot does not create the real SMTP sender.
 */
@Component
@Profile("dev")
public class ConsoleMailSender extends JavaMailSenderImpl {

    private static final Logger log = LoggerFactory.getLogger(ConsoleMailSender.class);

    @Override
    protected void doSend(MimeMessage[] mimeMessages, Object[] originalMessages) {
        for (MimeMessage m : mimeMessages) {
            try {
                log.info("""

                        ===== EMAIL (dev profile, not sent) =====
                        To:      {}
                        Cc:      {}
                        Subject: {}

                        {}
                        ==========================================""",
                        direcciones(m.getRecipients(Message.RecipientType.TO)),
                        direcciones(m.getRecipients(Message.RecipientType.CC)),
                        m.getSubject(),
                        texto(m));
            } catch (Exception e) {
                log.warn("Could not print the email: {}", e.getMessage());
            }
        }
    }

    private static String direcciones(Address[] a) {
        return a == null ? "-" : Arrays.stream(a).map(Address::toString).collect(Collectors.joining(", "));
    }

    /** Plain-text body, plus the names of the attachments. */
    private static String texto(Part p) throws Exception {
        if (p.getFileName() != null) return "[attachment: " + p.getFileName() + "]";
        if (p.isMimeType("text/plain")) return String.valueOf(p.getContent());
        if (p.getContent() instanceof Multipart mp) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < mp.getCount(); i++) {
                String t = texto(mp.getBodyPart(i));
                if (!t.isBlank()) sb.append(t).append("\n");
            }
            return sb.toString().trim();
        }
        return "";
    }
}
