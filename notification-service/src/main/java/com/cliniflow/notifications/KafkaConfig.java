package com.cliniflow.notifications;

import com.cliniflow.contrats.Sujets;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.kafka.DefaultKafkaProducerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    @Bean
    public Clock horloge() {
        return Clock.systemUTC();
    }

    @Bean
    public NewTopic sujetRendezVousConfirmes() {
        return TopicBuilder.name(Sujets.RENDEZVOUS_CONFIRMES).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic sujetRejets() {
        return TopicBuilder.name(Sujets.RENDEZVOUS_CONFIRMES_DLQ).partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic sujetComptesRendus() {
        return TopicBuilder.name(Sujets.NOTIFICATIONS_ENVOYEES).partitions(3).replicas(1).build();
    }

    /**
     * Les comptes rendus partent en JSON (ObjectMapper de Spring Boot, dates ISO 8601) ;
     * les messages rejetés illisibles sont recopiés tels quels (octets bruts) dans la DLQ.
     */
    @Bean
    public DefaultKafkaProducerFactoryCustomizer serialisation(ObjectMapper objectMapper) {
        return factory -> {
            JsonSerializer<Object> json = new JsonSerializer<>(objectMapper);
            json.setAddTypeInfo(false);
            Map<Class<?>, Serializer<?>> parType = new LinkedHashMap<>();
            parType.put(byte[].class, new ByteArraySerializer());
            parType.put(Object.class, json);
            @SuppressWarnings({"unchecked", "rawtypes"})
            DefaultKafkaProducerFactory<Object, Object> f = (DefaultKafkaProducerFactory) factory;
            f.setValueSerializer(new DelegatingByTypeSerializer(parType, true));
        };
    }

    /**
     * Gestion des échecs : quelques nouvelles tentatives espacées, puis le message part dans
     * rendezvous.confirmes.dlq (même partition 0) avec les en-têtes d'exception pour analyse.
     * Un événement invalide n'est pas retenté : il ne deviendra jamais valide.
     */
    @Bean
    public DefaultErrorHandler gestionnaireErreurs(KafkaTemplate<String, Object> kafka,
                                                   @Value("${cliniflow.notifications.tentatives}") long tentatives,
                                                   @Value("${cliniflow.notifications.delai-tentative}") Duration delai) {
        var recuperateur = new DeadLetterPublishingRecoverer(kafka,
                (enregistrement, exception) -> new TopicPartition(Sujets.RENDEZVOUS_CONFIRMES_DLQ, 0));
        var gestionnaire = new DefaultErrorHandler(recuperateur, new FixedBackOff(delai.toMillis(), tentatives));
        gestionnaire.addNotRetryableExceptions(EvenementInvalideException.class);
        return gestionnaire;
    }
}
