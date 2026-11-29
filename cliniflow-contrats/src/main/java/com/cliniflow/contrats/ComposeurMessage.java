package com.cliniflow.contrats;

import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;

/**
 * Compose l'avis de confirmation dans la langue préférée du patient.
 * Fonction pure : même entrée, même sortie, aucun effet de bord. Elle se teste sans Kafka ni fournisseur.
 * Le corps reste court pour tenir dans un SMS (moins de 300 caractères).
 */
public final class ComposeurMessage {

    private static final Locale FR_CA = Locale.forLanguageTag("fr-CA");
    private static final Locale EN_CA = Locale.forLanguageTag("en-CA");

    private ComposeurMessage() {
    }

    public static MessageCompose composer(RendezVousConfirme evenement) {
        if (evenement.enAnglais()) {
            String date = formater(evenement, EN_CA);
            return new MessageCompose("CliniFlow: appointment confirmed",
                    "Hello " + evenement.patientPrenom() + ", your appointment with " + evenement.professionnel()
                            + " is confirmed for " + date + ". Call the clinic to reschedule.");
        }
        String date = formater(evenement, FR_CA);
        return new MessageCompose("CliniFlow : rendez-vous confirmé",
                "Bonjour " + evenement.patientPrenom() + ", votre rendez-vous avec " + evenement.professionnel()
                        + " est confirmé le " + date + ". Pour le déplacer, communiquez avec la clinique.");
    }

    private static String formater(RendezVousConfirme evenement, Locale locale) {
        String jour = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(evenement.debut());
        String heure = DateTimeFormatter.ofPattern(locale == FR_CA ? "HH 'h' mm" : "h:mm a", locale)
                .format(evenement.debut());
        return jour + (locale == FR_CA ? " à " : " at ") + heure;
    }
}
