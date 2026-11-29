package com.cliniflow.config;

import com.cliniflow.contrats.NotificationEnvoyee;
import com.cliniflow.contrats.Sujets;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.kafka.DefaultKafkaProducerFactoryCustomizer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

/** Configuration Kafka, chargée seulement quand cliniflow.kafka.enabled=true. */
@Configuration
@ConditionalOnProperty(prefix = "cliniflow.kafka", name = "enabled", havingValue = "true")
public class KafkaConfig {

    /** Crée les sujets au démarrage s'ils n'existent pas (pratique en local, géré par l'infrastructure en production). */
    @Bean
    public NewTopic sujetRendezVousConfirmes() {
        return TopicBuilder.name(Sujets.RENDEZVOUS_CONFIRMES).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic sujetNotificationsEnvoyees() {
        return TopicBuilder.name(Sujets.NOTIFICATIONS_ENVOYEES).partitions(3).replicas(1).build();
    }

    /**
     * Réutilise l'ObjectMapper de Spring Boot : les dates sortent au format ISO 8601
     * (« 2026-11-03T09:30:00 ») au lieu de tableaux de nombres, comme le prévoit le contrat.
     */
    @Bean
    @SuppressWarnings("unchecked")
    public DefaultKafkaProducerFactoryCustomizer serialisationJson(ObjectMapper objectMapper) {
        return factory -> {
            JsonSerializer<Object> serialiseur = new JsonSerializer<>(objectMapper);
            serialiseur.setAddTypeInfo(false);
            ((DefaultKafkaProducerFactory<Object, Object>) factory).setValueSerializer(serialiseur);
        };
    }

    /**
     * Fabrique dédiée au sujet notifications.envoyees : le type cible est fixé (pas d'en-tête de type),
     * et ErrorHandlingDeserializer évite qu'un message illisible bloque la partition indéfiniment.
     */
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, NotificationEnvoyee> fabriqueEcouteurAvis(
            KafkaProperties proprietes, ObjectMapper objectMapper) {
        JsonDeserializer<NotificationEnvoyee> json = new JsonDeserializer<>(NotificationEnvoyee.class, objectMapper, false);
        Map<String, Object> config = proprietes.buildConsumerProperties(null);
        var consommateurs = new DefaultKafkaConsumerFactory<>(config,
                new ErrorHandlingDeserializer<>(new StringDeserializer()), new ErrorHandlingDeserializer<>(json));
        var fabrique = new ConcurrentKafkaListenerContainerFactory<String, NotificationEnvoyee>();
        fabrique.setConsumerFactory(consommateurs);
        fabrique.setCommonErrorHandler(new DefaultErrorHandler(new FixedBackOff(1000L, 2)));
        fabrique.setAutoStartup(true);
        return fabrique;
    }
}
