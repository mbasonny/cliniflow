package com.cliniflow.acceptation;

import static org.assertj.core.api.Assertions.assertThat;

import com.cliniflow.triage.EtatConscience;
import com.cliniflow.triage.StrategieAdulte;
import com.cliniflow.triage.StrategiePediatrique;
import com.cliniflow.triage.TriageService;
import com.cliniflow.triage.dto.EvaluationTriageRequest;
import com.cliniflow.triage.dto.EvaluationTriageResponse;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.List;

/**
 * Définitions des étapes. Les annotations Given, When, Then fonctionnent quelle que soit
 * la langue du fichier .feature : Cucumber associe les étapes par leur texte.
 */
public class TriageSteps {

    private final TriageService service = new TriageService(List.of(new StrategieAdulte(), new StrategiePediatrique()));

    private int age;
    private int frequence;
    private int saturation;
    private double temperature;
    private int douleur;
    private EvaluationTriageResponse resultat;

    /** Valeurs normales par défaut : chaque scénario ne précise que ce qui compte pour lui. */
    @Before
    public void valeursNormales() {
        age = 40;
        frequence = 80;
        saturation = 98;
        temperature = 36.8;
        douleur = 0;
    }

    @Given("un appelant de {int} ans")
    public void unAppelantDe(int age) {
        this.age = age;
    }

    @Given("une saturation en oxygène de {int} %")
    public void uneSaturation(int saturation) {
        this.saturation = saturation;
    }

    @Given("une fréquence cardiaque de {int}")
    public void uneFrequence(int frequence) {
        this.frequence = frequence;
    }

    @Given("une température de {int},{int} °C")
    public void uneTemperature(int entier, int decimale) {
        this.temperature = entier + decimale / 10.0;
    }

    @Given("une douleur de {int} sur 10")
    public void uneDouleur(int douleur) {
        this.douleur = douleur;
    }

    @When("l'infirmière lance l'évaluation")
    public void evaluer() {
        resultat = service.evaluer(new EvaluationTriageRequest(age, frequence, saturation, temperature, douleur,
                EtatConscience.ALERTE));
    }

    @Then("le niveau proposé est {int}")
    public void niveau(int attendu) {
        assertThat(resultat.niveau()).isEqualTo(attendu);
    }

    @Then("l'orientation proposée est {string}")
    public void orientation(String attendue) {
        assertThat(resultat.orientation().name()).isEqualTo(attendue);
    }

    @Then("la raison {string} est affichée")
    public void raison(String attendue) {
        assertThat(resultat.raisons()).contains(attendue);
    }

    @Then("la stratégie utilisée est {string}")
    public void strategie(String attendue) {
        assertThat(resultat.strategie()).isEqualTo(attendue);
    }
}
