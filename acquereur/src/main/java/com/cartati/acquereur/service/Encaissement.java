package com.cartati.acquereur.service;

import com.cartati.acquereur.client.SwitchClient;
import com.cartati.acquereur.domain.*;
import com.cartati.acquereur.dto.Carte;
import com.cartati.acquereur.dto.Vues.Resultat;
import com.cartati.acquereur.exception.BusinessException;
import com.cartati.acquereur.repository.*;
import java.time.Clock;
import java.util.*;
import org.slf4j.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class Encaissement {
    private static final Logger log = LoggerFactory.getLogger(Encaissement.class);
    private final TransactionTemplate tx;
    private final Commandes commandes;
    private final Paiements paiements;
    private final Empreinte empreinte;
    private final Clock clock;
    private final SwitchClient client;
    private final Suivi suivi;

    public Encaissement(TransactionTemplate tx, Commandes commandes, Paiements paiements, Empreinte empreinte,
                        Clock clock, SwitchClient client, Suivi suivi) {
        this.tx = tx;
        this.commandes = commandes;
        this.paiements = paiements;
        this.empreinte = empreinte;
        this.clock = clock;
        this.client = client;
        this.suivi = suivi;
    }

    private record Reservation(Paiement paiement, boolean nouvelle) {}

    public Resultat payer(UUID acheteur, UUID commande, long montant, Carte carte, String token) {
        carte.verifier(clock);
        String hash = empreinte.calculer(commande, montant, carte);
        Reservation reservation = tx.execute(status -> {
            var achat = commandes.findByIdAndAcheteur(commande, acheteur).orElseThrow(BusinessException::missing);
            var existant = paiements.findByCommandeId(commande);
            if (existant.isPresent()) {
                var p = existant.get();
                MDC.put("transactionId", p.id.toString());
                if (!hash.equals(p.empreinte)) throw BusinessException.conflict("CONFLIT_IDEMPOTENCE");
                return new Reservation(p, false);
            }
            achat.verifier(clock.instant(), montant);
            var paiement = new Paiement(achat, carte.masque(), hash, clock.instant());
            MDC.put("transactionId", paiement.id.toString());
            return new Reservation(paiements.save(paiement), true);
        });
        var p = reservation.paiement();
        if (!reservation.nouvelle()) return new Resultat(p);
        log.info("Paiement créé EN_ATTENTE");
        return suivi.appliquer(p.id, client.autoriser(p, carte, token), "AUTORISATION");
    }

    public Resultat confirmer(UUID acheteur, UUID id, String code, String token) {
        tx.executeWithoutResult(status -> {
            var p = suivi.obtenir(id, acheteur, null);
            if (p.statut != Statut.OTP_REQUIS || p.operation != null || !clock.instant().isBefore(p.otpFin)) {
                throw BusinessException.conflict("OTP_INDISPONIBLE");
            }
            p.operation = "OTP";
            p.consulterApres = clock.instant().plusSeconds(10);
        });
        return suivi.appliquer(id, client.otp(id, code, token), "OTP");
    }
}
