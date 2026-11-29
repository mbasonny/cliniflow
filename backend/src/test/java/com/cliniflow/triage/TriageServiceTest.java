package com.cliniflow.triage;

import static org.assertj.core.api.Assertions.assertThat;

import com.cliniflow.triage.dto.EvaluationTriageRequest;
import com.cliniflow.triage.dto.EvaluationTriageResponse;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests unitaires purs : aucune dépendance Spring, exécution en quelques millisecondes. */
class TriageServiceTest {

    private final TriageService service =
            new TriageService(List.of(new StrategieAdulte(), new StrategiePediatrique()));

    private static EvaluationTriageRequest signes(int age, int fc, int sat, double temp, int douleur, EtatConscience c) {
        return new EvaluationTriageRequest(age, fc, sat, temp, douleur, c);
    }

    @Test
    @DisplayName("Un adulte sans signe d'alerte est non urgent et orienté vers les autosoins")
    void adulteStable() {
        EvaluationTriageResponse r = service.evaluer(signes(40, 75, 98, 36.8, 1, EtatConscience.ALERTE));

        assertThat(r.niveau()).isEqualTo(5);
        assertThat(r.orientation()).isEqualTo(Orientation.AUTOSOINS);
        assertThat(r.strategie()).isEqualTo("ADULTE");
        assertThat(r.raisons()).containsExactly("Aucun signe d'alerte");
    }

    @Test
    @DisplayName("Le critère le plus grave l'emporte et toutes les raisons sont conservées")
    void plusGraveLEmporte() {
        EvaluationTriageResponse r = service.evaluer(signes(34, 128, 91, 39.4, 7, EtatConscience.ALERTE));

        assertThat(r.niveau()).isEqualTo(2);
        assertThat(r.orientation()).isEqualTo(Orientation.URGENCE);
        assertThat(r.raisons()).contains("Saturation en oxygène inférieure à 92 %", "Fréquence cardiaque anormale",
                "Douleur modérée", "Fièvre");
    }

    @Test
    @DisplayName("Un patient inconscient est toujours au niveau 1, quel que soit son âge")
    void inconscient() {
        assertThat(service.evaluer(signes(70, 80, 97, 37.0, 0, EtatConscience.INCONSCIENT)).niveau()).isEqualTo(1);
        assertThat(service.evaluer(signes(3, 110, 97, 37.0, 0, EtatConscience.INCONSCIENT)).niveau()).isEqualTo(1);
    }

    @ParameterizedTest(name = "fréquence {0} chez un enfant de {1} an(s) donne le niveau {2}")
    @CsvSource({
            "130, 3, 5",   // normal pour un jeune enfant
            "130, 30, 2",  // tachycardie chez l'adulte
            "150, 10, 2",  // au-dessus du seuil de 140 pour un enfant de 10 ans
            "150, 2, 5"    // sous le seuil de 160 pour un enfant de 2 ans
    })
    void frequenceSelonAge(int frequence, int age, int niveauAttendu) {
        EvaluationTriageResponse r = service.evaluer(signes(age, frequence, 98, 37.0, 0, EtatConscience.ALERTE));
        assertThat(r.niveau()).isEqualTo(niveauAttendu);
    }

    @Test
    @DisplayName("La fièvre chez un nourrisson est très urgente")
    void fievreNourrisson() {
        EvaluationTriageResponse r = service.evaluer(signes(0, 140, 98, 38.2, 0, EtatConscience.ALERTE));

        assertThat(r.niveau()).isEqualTo(2);
        assertThat(r.strategie()).isEqualTo("PEDIATRIQUE");
    }
}
