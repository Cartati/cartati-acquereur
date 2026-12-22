package com.cartati.acquereur.service;

import com.cartati.acquereur.client.SwitchClient;
import com.cartati.acquereur.domain.Statut;
import com.cartati.acquereur.dto.Vues.Resultat;
import com.cartati.acquereur.exception.BusinessException;
import java.util.UUID;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class Annulations {
    private final TransactionTemplate tx;
    private final Suivi suivi;
    private final SwitchClient client;
    private final Clock clock;

    public Annulations(TransactionTemplate tx, Suivi suivi, SwitchClient client, Clock clock) {
        this.tx = tx;
        this.suivi = suivi;
        this.client = client;
        this.clock = clock;
    }

    public Resultat annuler(UUID id, String marchand, String token) {
        Resultat connu = tx.execute(status -> {
            var p = suivi.obtenir(id, null, marchand);
            if (p.statut == Statut.ANNULEE || "ANNULATION".equals(p.operation)) return new Resultat(p);
            if (p.statut != Statut.AUTORISEE || p.operation != null) throw BusinessException.conflict("ANNULATION_INTERDITE");
            p.operation = "ANNULATION";
            p.consulterApres = clock.instant().plusSeconds(10);
            return null;
        });
        if (connu != null) return connu;
        try {
            return suivi.appliquer(id, client.annuler(id, token), "ANNULATION");
        } catch (BusinessException e) {
            if ("CONFLIT_SWITCH".equals(e.getMessage()) || "SWITCH_ABSENT".equals(e.getMessage())) {
                tx.executeWithoutResult(status -> {
                    var p = suivi.obtenir(id, null, marchand);
                    if ("ANNULATION".equals(p.operation)) p.operation = null;
                });
            }
            throw e;
        }
    }
}
