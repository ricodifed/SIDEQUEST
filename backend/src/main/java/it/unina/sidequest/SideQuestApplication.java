package it.unina.sidequest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SideQuestApplication {

    public static void main(String[] args) {
        SpringApplication.run(SideQuestApplication.class, args);
    }
}
