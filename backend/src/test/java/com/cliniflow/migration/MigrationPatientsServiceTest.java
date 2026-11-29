package com.cliniflow.migration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cliniflow.patient.Langue;
import com.cliniflow.patient.Patient;
import com.cliniflow.patient.PatientRepository;
import com.cliniflow.patient.dto.PatientRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MigrationPatientsServiceTest {

    @Mock
    private PatientRepository repository;

    private MigrationPatientsService service;

    @BeforeEach
    void preparer() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        service = new MigrationPatientsService(repository, validator);
        when(repository.existsByNumeroAssuranceMaladie(anyString())).thenReturn(false);
    }

    private RapportMigration importer(String contenu) throws Exception {
        return service.importer(new ByteArrayInputStream(contenu.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void transformeUneLigneAccessEnRequeteNormalisee() {
        PatientRequest r = service.transformer("TREMBLAY; julie ;12/04/1985;trej 8554 1218;;514-555-0101;Anglais");

        assertThat(r.nom()).isEqualTo("Tremblay");
        assertThat(r.prenom()).isEqualTo("Julie");
        assertThat(r.dateNaissance()).isEqualTo(LocalDate.of(1985, 4, 12));
        assertThat(r.numeroAssuranceMaladie()).isEqualTo("TREJ85541218");
        assertThat(r.courriel()).isNull();
        assertThat(r.languePreferee()).isEqualTo(Langue.EN);
    }

    @Test
    void importeLesLignesValidesEtRendCompteDesRejets() throws Exception {
        String csv = """
                NOM;PRENOM;DATE_NAISSANCE;NO_RAMQ;COURRIEL;TELEPHONE;LANGUE
                Tremblay;Julie;1985-04-12;TREJ85541218;julie@example.com;514-555-0101;FR
                Gagnon;Marc;03/09/1962;GAGM62090311;;418-555-0144;FR
                Roy;Emily;2016-01-25;ROYE165125;;;EN
                Côté;Amadou;1990-07-30;TREJ85541218;;;FR
                Ligne;incomplete
                Bouchard;Lise;31/02/1970;BOUL70523112;;;FR
                """;

        RapportMigration rapport = importer(csv);

        assertThat(rapport.lignesLues()).isEqualTo(6);
        assertThat(rapport.importees()).isEqualTo(2);
        assertThat(rapport.rejetees()).isEqualTo(4);
        assertThat(rapport.erreurs()).extracting(RapportMigration.ErreurLigne::ligne).containsExactly(4, 5, 6, 7);
        assertThat(rapport.erreurs().get(0).message()).contains("numeroAssuranceMaladie");
        assertThat(rapport.erreurs().get(1).message()).contains("double");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Patient>> enregistres = ArgumentCaptor.forClass(List.class);
        verify(repository).saveAll(enregistres.capture());
        assertThat(enregistres.getValue()).extracting(Patient::getNom).containsExactly("Tremblay", "Gagnon");
    }

    @Test
    void refuseUnFichierSansLEnteteAttendu() throws Exception {
        RapportMigration rapport = importer("nom,prenom\nTremblay,Julie\n");

        assertThat(rapport.importees()).isZero();
        assertThat(rapport.erreurs().get(0).message()).contains("En-tête attendu");
    }

    @Test
    void ignoreUnPatientDejaPresentDansLaBase() throws Exception {
        when(repository.existsByNumeroAssuranceMaladie("TREJ85541218")).thenReturn(true);

        RapportMigration rapport = importer("""
                NOM;PRENOM;DATE_NAISSANCE;NO_RAMQ;COURRIEL;TELEPHONE;LANGUE
                Tremblay;Julie;1985-04-12;TREJ85541218;;;FR
                """);

        assertThat(rapport.rejetees()).isEqualTo(1);
        verify(repository).saveAll(anyList());
    }
}
