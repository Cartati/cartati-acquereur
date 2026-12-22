package com.cartati.acquereur.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;
import java.time.Instant;

@Entity
public class Remboursement {
    @Id public UUID id;
    public UUID paiementId;
    public UUID cle;
    public BigDecimal montant;
    public BigDecimal cumulAttendu;
    public Instant creeLe;
    public Instant confirmeLe;
    public boolean refuse;

    protected Remboursement() {}

    public Remboursement(Paiement p, UUID cle, long montant, Instant now) {
        this.id = UUID.randomUUID();
        this.paiementId = p.id;
        this.cle = cle;
        this.montant = Argent.mad(montant);
        this.cumulAttendu = p.rembourse.add(this.montant);
        this.creeLe = now;
    }
}
