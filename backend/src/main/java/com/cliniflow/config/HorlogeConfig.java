package com.cliniflow.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HorlogeConfig {

    /** Heure locale du Québec. Les tests remplacent ce bean par une horloge figée. */
    @Bean
    public Clock horloge() {
        return Clock.system(ZoneId.of("America/Toronto"));
    }
}
