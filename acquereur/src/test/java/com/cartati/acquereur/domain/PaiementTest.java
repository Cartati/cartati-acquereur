package com.cartati.acquereur.domain;

import com.cartati.acquereur.dto.Carte;
import com.cartati.acquereur.exception.BusinessException;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
import static com.cartati.acquereur.domain.Statut.*;

class PaiementTest {
    final Instant now = Instant.parse("2026-12-22T12:00:00Z");
    final Clock clock = Clock.fixed(now, ZoneOffset.UTC);

    @Test void luhnEtDernierMois() {
        var carte = new Carte("4000000000000002", "12/26", "000");
        carte.verifier(clock);
        assertThat(carte.masque()).isEqualTo("400000******0002");
        assertThat(carte.toString()).doesNotContain(carte.numero(), carte.cvv(), carte.expiration());
        for (Carte invalide : new Carte[]{new Carte(carte.numero(),"11/26","000"),
                new Carte("4000000000000001","12/26","000"), new Carte(carte.numero(),"13/26","000"),
                new Carte(carte.numero(),"12/26","00")}) {
            assertThatThrownBy(() -> invalide.verifier(clock)).isInstanceOf(BusinessException.class);
        }
    }

    @Test void conversionExacte() {
        assertThat(Argent.centimes(new BigDecimal("8500.00"))).isEqualTo(850000L);
        assertThatThrownBy(() -> Argent.mad(0)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> Argent.centimes(new BigDecimal("1.234"))).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> Argent.centimes(new BigDecimal("1E20"))).isInstanceOf(BusinessException.class);
    }

    @Test void transitionsEtExpiration() {
        var commande = new Commande(UUID.randomUUID(), "A", "TPE", "T1", 1500, now);
        assertThatThrownBy(() -> commande.verifier(now.plusSeconds(300), 1500)).hasMessage("SESSION_EXPIREE");
        var p = new Paiement(commande, "400000******0002", "hash", now);
        assertThat(p.statut).isEqualTo(EN_ATTENTE);
        assertThatThrownBy(() -> p.appliquer(CAPTUREE,null,null,now,"TEST",0)).hasMessage("TRANSITION_INTERDITE");
        p.appliquer(OTP_REQUIS,null,null,now,"TEST",0);
        p.appliquer(ANNULEE,null,null,now,"TEST",0);
        assertThatThrownBy(() -> p.appliquer(AUTORISEE,null,null,now,"TEST",0)).hasMessage("TRANSITION_INTERDITE");
        assertThat(p.historique).hasSize(3);
    }
}
