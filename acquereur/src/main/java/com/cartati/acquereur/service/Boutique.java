package com.cartati.acquereur.service;

import com.cartati.acquereur.domain.Commande;
import com.cartati.acquereur.dto.Vues.Achat;
import com.cartati.acquereur.exception.BusinessException;
import com.cartati.acquereur.repository.*;
import com.cartati.acquereur.security.Acces;
import java.time.Clock;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Boutique {
    public record Produit(String id, long prix, long livraison) {}
    public static final List<Produit> CATALOGUE = List.of(new Produit("ATLAS_PRO", 820000, 30000),
            new Produit("SSD", 79000, 3000), new Produit("SOURIS", 24900, 3000));
    private final Commandes commandes;
    private final Paiements paiements;
    private final Acces acces;
    private final Clock clock;

    public Boutique(Commandes commandes, Paiements paiements, Acces acces, Clock clock) {
        this.commandes = commandes;
        this.paiements = paiements;
        this.acces = acces;
        this.clock = clock;
    }

    @Transactional
    public Achat commander(UUID acheteur, String produit) {
        var article = CATALOGUE.stream().filter(p -> p.id.equals(produit)).findFirst().orElseThrow(BusinessException::invalid);
        return new Achat(commandes.save(new Commande(acheteur, acces.boutique(), article.id, null,
                Math.addExact(article.prix, article.livraison), clock.instant())), null);
    }

    @Transactional
    public Achat lire(UUID acheteur, UUID id) {
        var commande = commandes.findByIdAndAcheteur(id, acheteur).orElseThrow(BusinessException::missing);
        return new Achat(commande, paiements.findByCommandeId(id).map(p -> p.id).orElse(null));
    }
}
