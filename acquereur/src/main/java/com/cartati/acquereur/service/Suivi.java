package com.cartati.acquereur.service;

import com.cartati.acquereur.client.SwitchClient;
import com.cartati.acquereur.domain.*;
import com.cartati.acquereur.dto.Vues.Resultat;
import com.cartati.acquereur.exception.BusinessException;
import com.cartati.acquereur.repository.Paiements;
import java.time.Clock;
import com.cartati.acquereur.repository.Remboursements;
import java.util.*;
import org.slf4j.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class Suivi {
    private static final Logger log = LoggerFactory.getLogger(Suivi.class);
    private final TransactionTemplate tx;
    private final Paiements paiements;
    private final SwitchClient client;
    private final Clock clock;
    private final Remboursements retours;

    public Suivi(TransactionTemplate tx, Paiements paiements, SwitchClient client, Clock clock, Remboursements retours) {
        this.retours = retours;
        this.tx = tx;
        this.paiements = paiements;
        this.client = client;
        this.clock = clock;
    }

    Paiement obtenir(UUID id, UUID acheteur, String marchand) {
        MDC.put("transactionId", id.toString());
        var p = paiements.verrouiller(id).orElseThrow(BusinessException::missing);
        if (acheteur != null ? !p.commande.acheteur.equals(acheteur) : !p.commande.commercant.equals(marchand)) {
            throw BusinessException.missing();
        }
        return p;
    }

    public Resultat consulter(UUID id, UUID acheteur, String marchand, String token) {
        Resultat dejaConnu = tx.execute(status -> {
            var p = obtenir(id, acheteur, marchand);
            if (p.statut == Statut.ANNULEE || p.statut == Statut.REFUSEE
                    || (p.statut == Statut.REMBOURSEE && p.commande.montant.compareTo(p.rembourse) == 0)
                    || clock.instant().isBefore(p.consulterApres)) return new Resultat(p);
            p.consulterApres = clock.instant().plusSeconds(3);
            return null;
        });
        if (dejaConnu != null) return dejaConnu;
        return appliquer(id, client.statut(id, token), "CONSULTATION");
    }

    Resultat appliquer(UUID id, SwitchClient.Reponse reponse, String source) {
        return tx.execute(status -> {
            var p = paiements.verrouiller(id).orElseThrow(BusinessException::missing);
            if (reponse == null) return new Resultat(p);
            boolean detail = !source.equals("AUTORISATION") && !source.equals("OTP");
            reponse.verifier(p, detail);
            long cumul = detail ? reponse.montantRembourse() : 0;
            if (p.statut == reponse.statut() && Argent.centimes(p.rembourse) == cumul) return new Resultat(p);
            if (source.equals("OTP") && !Set.of(Statut.AUTORISEE, Statut.REFUSEE).contains(reponse.statut())) {
                throw BusinessException.conflict("TRANSITION_INTERDITE");
            }
            // L'expiration ne donne jamais à A le droit d'annuler de sa propre initiative.
            if (reponse.statut() == Statut.OTP_REQUIS) {
                // Le GET expose majLe. Une consultation tardive ne redémarre pas le délai.
                var decision = detail ? reponse.majLe() : reponse.dateHeure();
                var limite = decision.plusSeconds(300);
                p.appliquer(reponse.statut(), null, null, clock.instant(), source, 0);
                if (limite.isBefore(p.otpFin)) p.otpFin = limite;
                return new Resultat(p);
            }
            if (reponse.statut() == Statut.REMBOURSEE && p.operationId != null) {
                var retour = retours.findById(p.operationId).orElseThrow();
                if (Argent.centimes(retour.cumulAttendu) != cumul) throw BusinessException.conflict("CUMUL_INCOHERENT");
                retour.confirmeLe = clock.instant();
            }
            p.appliquer(reponse.statut(), reponse.codeRefus(), reponse.numeroAutorisation(), clock.instant(), source, cumul);
            p.operation = null;
            p.operationId = null;
            log.info("Réponse {} reçue, état {}", source, p.statut);
            return new Resultat(p);
        });
    }
}
