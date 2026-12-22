package com.cartati.acquereur.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;
import com.cartati.acquereur.exception.BusinessException;

@Entity
public class Commande {
    public enum Canal { EN_LIGNE, TPE }
    @Id public UUID id;
    public UUID acheteur;
    public String commercant;
    public String produit;
    public String terminal;
    @Enumerated(EnumType.STRING) public Canal canal;
    public BigDecimal montant;
    public Instant creeLe;
    public Instant expireLe;

    protected Commande() {}

    public Commande(UUID acheteur, String commercant, String produit, String terminal, long centimes, Instant now) {
        this.id = UUID.randomUUID();
        this.acheteur = acheteur;
        this.commercant = commercant;
        this.produit = produit;
        this.terminal = terminal;
        this.canal = terminal == null ? Canal.EN_LIGNE : Canal.TPE;
        this.montant = Argent.mad(centimes);
        this.creeLe = now;
        this.expireLe = now.plusSeconds(terminal == null ? 1800 : 300);
    }

    public void verifier(Instant now, long centimes) {
        if (!expireLe.isAfter(now)) throw BusinessException.conflict("SESSION_EXPIREE");
        if (centimes != Argent.centimes(montant)) throw BusinessException.conflict("MONTANT_INCORRECT");
    }
}
