package com.cliniflow.notifications;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class RegistreIdempotenceMemoireTest {

    @Test
    void leRegistreEstBorneEtOublieLesPlusAnciens() {
        var registre = new RegistreIdempotenceMemoire(2);
        UUID premier = UUID.randomUUID();
        registre.marquerTraite(premier);
        registre.marquerTraite(UUID.randomUUID());
        registre.marquerTraite(UUID.randomUUID());

        assertThat(registre.taille()).isEqualTo(2);
        assertThat(registre.dejaTraite(premier)).isFalse();
    }
}
