package com.cliniflow.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.kafka.DefaultKafkaProducerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

@Configuration
public class KafkaConfig {

    /** Crée le sujet au démarrage s'il n'existe pas (pratique en local, géré par l'infrastructure en production). */
    @Bean
    public NewTopic sujetRendezVousConfirmes(@Value("${cliniflow.kafka.sujet-rendezvous-confirmes}") String nom) {
        return TopicBuilder.name(nom).partitions(3).replicas(1).build();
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
}
