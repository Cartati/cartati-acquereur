package com.cartati.acquereur.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import jakarta.persistence.*;
import com.cartati.acquereur.exception.BusinessException;

@Entity
public class Paiement {
    @Id public UUID id;
    @OneToOne(optional = false) public Commande commande;
    public String carteMasquee;
    public String empreinte;
    @Enumerated(EnumType.STRING) public Statut statut;
    @Enumerated(EnumType.STRING) public Refus codeRefus;
    public String numeroAutorisation;
    public Instant creeLe;
    public Instant majLe;
    public Instant otpFin;
    public Instant consulterApres;
    public String operation;
    public UUID operationId;
    public BigDecimal rembourse;
    @Version public long version;

    @ElementCollection
    @CollectionTable(name = "historique", joinColumns = @JoinColumn(name = "paiement_id"))
    @OrderColumn(name = "rang")
    public List<Etape> historique = new ArrayList<>();

    protected Paiement() {}

    public Paiement(Commande commande, String masque, String empreinte, Instant now) {
        this.id = UUID.randomUUID();
        this.commande = commande;
        this.carteMasquee = masque;
        this.empreinte = empreinte;
        this.creeLe = now;
        this.majLe = now;
        this.consulterApres = now.plusSeconds(10);
        this.rembourse = BigDecimal.ZERO;
        this.statut = Statut.EN_ATTENTE;
        historique.add(new Etape(statut, now, "CREATION", 0));
    }

    public void appliquer(Statut cible, Refus refus, String numero, Instant now, String source, long cumul) {
        if (!statut.permet(cible) || (cible == Statut.REFUSEE) != (refus != null)
                || (cible == Statut.REMBOURSEE && (cumul <= Argent.centimes(rembourse)
                || cumul > Argent.centimes(commande.montant))) || (cible != Statut.REMBOURSEE && cumul != 0)) {
            throw BusinessException.conflict("TRANSITION_INTERDITE");
        }
        long difference = cumul - Argent.centimes(rembourse);
        rembourse = BigDecimal.valueOf(cumul, 2);
        statut = cible;
        codeRefus = refus;
        if (cible == Statut.AUTORISEE) numeroAutorisation = numero;
        if (cible == Statut.OTP_REQUIS) otpFin = now.plusSeconds(300);
        majLe = now;
        historique.add(new Etape(statut, now, source, difference));
    }

    @Embeddable
    public static class Etape {
        @Enumerated(EnumType.STRING) public Statut statut;
        public Instant dateHeure;
        public String origine;
        public long centimesRembourses;

        protected Etape() {}

        Etape(Statut statut, Instant date, String origine, long montant) {
            this.statut = statut;
            this.dateHeure = date;
            this.origine = origine;
            this.centimesRembourses = montant;
        }
    }
}
