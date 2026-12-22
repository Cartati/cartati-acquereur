package com.cartati.acquereur.merchant;

import com.cartati.acquereur.domain.*;
import com.cartati.acquereur.dto.Vues.Resultat;
import com.cartati.acquereur.exception.BusinessException;
import com.cartati.acquereur.repository.Paiements;
import java.time.*;
import java.util.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class Historique {
    private final Paiements paiements;
    public Historique(Paiements paiements) { this.paiements = paiements; }

    public record Liste(List<Resultat> transactions, long total, int pages) {}
    public record Detail(Resultat paiement, List<Paiement.Etape> historique) {}

    public Liste filtrer(String marchand, LocalDate du, LocalDate au, Statut statut, UUID reference, int page, int taille) {
        if (page < 0 || page > 1000000 || taille < 1 || taille > 100 ||
                (du != null && au != null && du.isAfter(au))) throw BusinessException.invalid();
        Page<Paiement> result = paiements.findAll((root, query, cb) -> {
            var filtres = new ArrayList<Predicate>();
            filtres.add(cb.equal(root.get("commande").get("commercant"), marchand));
            if (reference != null) filtres.add(cb.equal(root.get("id"), reference));
            if (statut != null) filtres.add(cb.equal(root.get("statut"), statut));
            if (du != null) filtres.add(cb.greaterThanOrEqualTo(root.get("creeLe"), du.atStartOfDay().toInstant(ZoneOffset.UTC)));
            if (au != null) filtres.add(cb.lessThan(root.get("creeLe"), au.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC)));
            return cb.and(filtres.toArray(Predicate[]::new));
        }, PageRequest.of(page, taille, Sort.by(Sort.Direction.DESC, "creeLe", "id")));
        return new Liste(result.map(Resultat::new).getContent(), result.getTotalElements(), result.getTotalPages());
    }

    public Detail detail(String marchand, UUID id) {
        var p = paiements.findById(id).filter(t -> t.commande.commercant.equals(marchand))
                .orElseThrow(BusinessException::missing);
        return new Detail(new Resultat(p), List.copyOf(p.historique));
    }
}
