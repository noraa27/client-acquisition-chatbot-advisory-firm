package es.gestoria.chatbot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class GestoriaChatbotApplication {
    public static void main(String[] args) {
        SpringApplication.run(GestoriaChatbotApplication.class, args);
    }
}
