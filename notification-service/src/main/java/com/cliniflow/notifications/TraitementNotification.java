package com.cliniflow.notifications;

import com.cliniflow.contrats.Canal;
import com.cliniflow.contrats.ComposeurMessage;
import com.cliniflow.contrats.Masquage;
import com.cliniflow.contrats.NotificationEnvoyee;
import com.cliniflow.contrats.RendezVousConfirme;
import com.cliniflow.notifications.canaux.FabriqueCanaux;
import com.cliniflow.notifications.canaux.MessageNotification;
import com.cliniflow.notifications.canaux.ResultatEnvoi;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Logique métier d'un message, indépendante de Kafka : elle se teste sans courtier.
 * Valider → ignorer les doublons → composer → envoyer sur chaque canal → publier les comptes rendus.
 */
@Service
public class TraitementNotification {

    private static final Logger log = LoggerFactory.getLogger(TraitementNotification.class);

    public enum Statut { TRAITE, DOUBLON }

    public record Resultat(Statut statut, List<NotificationEnvoyee> envois) {
    }

    private final FabriqueCanaux canaux;
    private final RegistreIdempotence registre;
    private final PublicateurComptesRendus publicateur;
    private final MeterRegistry metriques;
    private final Clock horloge;

    public TraitementNotification(FabriqueCanaux canaux, RegistreIdempotence registre,
                                  PublicateurComptesRendus publicateur, MeterRegistry metriques, Clock horloge) {
        this.canaux = canaux;
        this.registre = registre;
        this.publicateur = publicateur;
        this.metriques = metriques;
        this.horloge = horloge;
    }

    public Resultat traiter(RendezVousConfirme evenement) {
        valider(evenement);
        if (registre.dejaTraite(evenement.evenementId())) {
            log.info("Événement {} déjà traité, ignoré (idempotence)", evenement.evenementId());
            metriques.counter("cliniflow.notifications.doublons").increment();
            return new Resultat(Statut.DOUBLON, List.of());
        }

        var message = ComposeurMessage.composer(evenement);
        List<NotificationEnvoyee> envois = new ArrayList<>();
        if (present(evenement.courriel())) {
            envois.add(envoyer(evenement, Canal.COURRIEL, evenement.courriel(), Masquage.courriel(evenement.courriel()),
                    message.sujet(), message.corps()));
        }
        if (present(evenement.telephone())) {
            envois.add(envoyer(evenement, Canal.SMS, evenement.telephone(), Masquage.telephone(evenement.telephone()),
                    message.sujet(), message.corps()));
        }
        envois.forEach(publicateur::publier);

        if (envois.stream().noneMatch(e -> e.statut() == com.cliniflow.contrats.StatutEnvoi.ENVOYE)) {
            throw new EnvoiImpossibleException("Aucun canal n'a pu envoyer l'avis du rendez-vous " + evenement.rendezVousId());
        }
        // Marqué seulement après un envoi réussi, pour qu'une relecture puisse réessayer sinon.
        registre.marquerTraite(evenement.evenementId());
        log.info("Avis du rendez-vous {} traité sur {} canal(aux)", evenement.rendezVousId(), envois.size());
        return new Resultat(Statut.TRAITE, List.copyOf(envois));
    }

    private NotificationEnvoyee envoyer(RendezVousConfirme e, Canal canal, String destinataire, String masque,
                                        String sujet, String corps) {
        ResultatEnvoi resultat;
        try {
            resultat = canaux.canal(canal).envoyer(new MessageNotification(destinataire, sujet, corps,
                    "rdv-" + e.rendezVousId()));
        } catch (RuntimeException panne) {
            // Un canal en panne ne doit pas empêcher l'autre canal de partir.
            resultat = ResultatEnvoi.echec(canal, "inconnu", panne.getMessage());
        }
        metriques.counter("cliniflow.notifications.envoyees", "canal", canal.name(), "statut", resultat.statut().name())
                .increment();
        return new NotificationEnvoyee(e.evenementId(), e.rendezVousId(), e.patientId(), canal, masque, sujet, corps,
                resultat.statut(), resultat.fournisseur(), resultat.identifiantFournisseur(), resultat.erreur(),
                Instant.now(horloge));
    }

    private static void valider(RendezVousConfirme e) {
        if (e == null || e.evenementId() == null || e.rendezVousId() == null || e.debut() == null
                || !present(e.patientPrenom()) || !present(e.professionnel())) {
            throw new EvenementInvalideException("Événement rendezvous.confirmes incomplet : " + e);
        }
        if (!present(e.courriel()) && !present(e.telephone())) {
            throw new EvenementInvalideException("Aucune coordonnée pour le rendez-vous " + e.rendezVousId());
        }
    }

    private static boolean present(String valeur) {
        return valeur != null && !valeur.isBlank();
    }
}
