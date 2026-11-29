package com.cliniflow.notifications;

import static org.assertj.core.api.Assertions.assertThat;

import com.cliniflow.contrats.Sujets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;

/**
 * Bout en bout avec un vrai courtier Kafka embarqué (KRaft) : un message JSON tel que l'API le publie
 * produit deux comptes rendus ; un message illisible finit dans la DLQ sans bloquer la partition.
 */
@SpringBootTest(properties = {
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "cliniflow.notifications.delai-tentative=100ms"})
@EmbeddedKafka(partitions = 1, kraft = true, topics = {Sujets.RENDEZVOUS_CONFIRMES,
        Sujets.NOTIFICATIONS_ENVOYEES, Sujets.RENDEZVOUS_CONFIRMES_DLQ})
class NotificationKafkaTest {

    @Autowired
    private EmbeddedKafkaBroker courtier;

    private void envoyer(String valeur) {
        var producteur = new DefaultKafkaProducerFactory<>(KafkaTestUtils.producerProps(courtier),
                new StringSerializer(), new StringSerializer()).createProducer();
        producteur.send(new ProducerRecord<>(Sujets.RENDEZVOUS_CONFIRMES, "42", valeur));
        producteur.close();
    }

    private Consumer<String, String> consommateur(String sujet) {
        Map<String, Object> config = KafkaTestUtils.consumerProps("test-" + UUID.randomUUID(), "true", courtier);
        config.put("auto.offset.reset", "earliest");
        var c = new DefaultKafkaConsumerFactory<>(config, new StringDeserializer(), new StringDeserializer()).createConsumer();
        courtier.consumeFromAnEmbeddedTopic(c, sujet);
        return c;
    }

    private static List<ConsumerRecord<String, String>> lire(Consumer<String, String> c, int attendus) {
        List<ConsumerRecord<String, String>> recus = new ArrayList<>();
        long limite = System.currentTimeMillis() + 20_000;
        while (recus.size() < attendus && System.currentTimeMillis() < limite) {
            KafkaTestUtils.getRecords(c, Duration.ofMillis(500)).forEach(recus::add);
        }
        return recus;
    }

    @Test
    void unRendezVousConfirmeProduitUnCompteRenduParCanal() {
        String id = UUID.randomUUID().toString();
        envoyer("""
                {"evenementId":"%s","rendezVousId":42,"patientId":1,"patientPrenom":"Julie",
                 "courriel":"julie.tremblay@example.com","telephone":"514-555-0101","langue":"EN",
                 "debut":"2026-12-03T09:30:00","professionnel":"Dre Martin","survenuLe":"2026-11-29T12:00:00Z"}
                """.formatted(id));

        try (var c = consommateur(Sujets.NOTIFICATIONS_ENVOYEES)) {
            var recus = lire(c, 2);
            assertThat(recus).hasSize(2);
            assertThat(recus).allSatisfy(r -> {
                assertThat(r.key()).isEqualTo("42");
                assertThat(r.value()).contains(id).contains("\"statut\":\"ENVOYE\"").contains("appointment confirmed")
                        .doesNotContain("julie.tremblay@example.com");
            });
        }

        try (var dlq = consommateur(Sujets.RENDEZVOUS_CONFIRMES_DLQ)) {
            envoyer("{ce n'est pas du JSON");
            var rejets = lire(dlq, 1);
            assertThat(rejets).hasSize(1);
            assertThat(rejets.get(0).value()).isEqualTo("{ce n'est pas du JSON");
        }
    }
}
