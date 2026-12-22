package com.cartati.acquereur.service;

import com.cartati.acquereur.client.SwitchClient;
import com.cartati.acquereur.domain.*;
import com.cartati.acquereur.dto.Vues.Resultat;
import com.cartati.acquereur.exception.BusinessException;
import com.cartati.acquereur.repository.Remboursements;
import java.util.UUID;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class Retours {
    private final TransactionTemplate tx;
    private final Suivi suivi;
    private final SwitchClient client;
    private final Remboursements retours;
    private final Clock clock;

    public Retours(TransactionTemplate tx, Suivi suivi, SwitchClient client, Remboursements retours, Clock clock) {
        this.tx = tx;
        this.suivi = suivi;
        this.client = client;
        this.retours = retours;
        this.clock = clock;
    }

    private record Reservation(UUID id, Resultat existant) {}

    public Resultat rembourser(UUID id, String marchand, UUID cle, long montant, String token) {
        Reservation reservation = tx.execute(status -> {
            var p = suivi.obtenir(id, null, marchand);
            var precedent = retours.findByPaiementIdAndCle(id, cle);
            if (precedent.isPresent()) {
                var r = precedent.get();
                if (Argent.centimes(r.montant) != montant) throw BusinessException.conflict("CONFLIT_IDEMPOTENCE");
                if (r.refuse) throw BusinessException.conflict("CONFLIT_SWITCH");
                return new Reservation(r.id, new Resultat(p));
            }
            if (p.operation != null || p.statut != Statut.CAPTUREE && p.statut != Statut.REMBOURSEE) {
                throw BusinessException.conflict("REMBOURSEMENT_INTERDIT");
            }
            var retour = new Remboursement(p, cle, montant, clock.instant());
            if (retour.cumulAttendu.compareTo(p.commande.montant) > 0) {
                throw BusinessException.conflict("MONTANT_DEPASSE");
            }
            retours.save(retour);
            p.operation = "REMBOURSEMENT";
            p.operationId = retour.id;
            p.consulterApres = clock.instant().plusSeconds(10);
            return new Reservation(retour.id, null);
        });
        if (reservation.existant != null) return reservation.existant;
        var demande = new SwitchClient.Remboursement(reservation.id, montant);
        try {
            return suivi.appliquer(id, client.rembourser(id, demande, token), "REMBOURSEMENT");
        } catch (BusinessException e) {
            if ("CONFLIT_SWITCH".equals(e.getMessage()) || "SWITCH_ABSENT".equals(e.getMessage())) {
                tx.executeWithoutResult(status -> {
                    var p = suivi.obtenir(id, null, marchand);
                    if (reservation.id.equals(p.operationId)) {
                        retours.findById(reservation.id).orElseThrow().refuse = true;
                        p.operationId = null;
                        p.operation = null;
                    }
                });
            }
            throw e;
        }
    }
}
