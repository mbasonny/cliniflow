package com.cliniflow.notifications.canaux;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cliniflow.contrats.Canal;
import com.cliniflow.contrats.StatutEnvoi;
import java.util.List;
import org.junit.jupiter.api.Test;

class CanauxSandboxTest {

    private static MessageNotification message(String destinataire) {
        return new MessageNotification(destinataire, "Sujet", "Corps", "rdv-1");
    }

    @Test
    void leCourrielSandboxAccepteUneAdresseEtRefuseLeDomaineInvalide() {
        var canal = new CanalCourrielSandbox();
        assertThat(canal.envoyer(message("a@example.com")).statut()).isEqualTo(StatutEnvoi.ENVOYE);
        assertThat(canal.envoyer(message("a@invalid.example")).statut()).isEqualTo(StatutEnvoi.ECHEC);
    }

    @Test
    void leSmsSandboxExigeUnNumeroComplet() {
        var canal = new CanalSmsSandbox();
        ResultatEnvoi ok = canal.envoyer(message("514-555-0101"));
        assertThat(ok.reussi()).isTrue();
        assertThat(ok.identifiantFournisseur()).startsWith("sandbox-sms-");
        assertThat(canal.envoyer(message("555-01")).reussi()).isFalse();
    }

    @Test
    void laFabriqueRetrouveChaqueCanal() {
        var fabrique = new FabriqueCanaux(List.of(new CanalSmsSandbox()));
        assertThat(fabrique.canal(Canal.SMS)).isInstanceOf(CanalSmsSandbox.class);
        assertThatThrownBy(() -> fabrique.canal(Canal.COURRIEL)).isInstanceOf(IllegalStateException.class);
    }
}
