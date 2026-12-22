package com.cartati.acquereur.dto;

import com.cartati.acquereur.domain.*;
import java.time.Instant;
import java.util.*;

public final class Vues {
    private Vues() {}

    public record Achat(UUID commandeId, String produit, long montant, String devise, Commande.Canal typePaiement,
                        Instant expireLe, UUID transactionId) {
        public Achat(Commande c, UUID paiement) {
            this(c.id, c.produit, Argent.centimes(c.montant), "MAD", c.canal, c.expireLe, paiement);
        }
    }

    public record Resultat(UUID transactionId, UUID commandeId, Statut statut, Refus codeRefus, String carteMasquee,
                           long montant, long montantRembourse, String devise, Instant creeLe, Instant majLe,
                           Instant otpFin, String operation, String numeroAutorisation, Commande.Canal typePaiement) {
        public Resultat(Paiement p) {
            this(p.id, p.commande.id, p.statut, p.codeRefus, p.carteMasquee, Argent.centimes(p.commande.montant),
                    Argent.centimes(p.rembourse), "MAD", p.creeLe, p.majLe, p.otpFin, p.operation,
                    p.numeroAutorisation, p.commande.canal);
        }
    }
}
