package com.cartati.acquereur.web;

import com.cartati.acquereur.dto.Carte;
import com.cartati.acquereur.dto.Vues.*;
import com.cartati.acquereur.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;

@RestController
@RequestMapping("/api/acquereur/v1")
public class BoutiqueController {
    public record Selection(@NotBlank String produit) {}
    public record DemandePaiement(@Positive long montant, @NotNull @Valid Carte carte) {}
    public record Code(@NotNull @Pattern(regexp = "[0-9]{6}") String code) {
        @Override public String toString() { return "Code[protégé]"; }
    }

    private final Boutique boutique;
    private final Encaissement encaissement;
    private final Suivi suivi;

    public BoutiqueController(Boutique boutique, Encaissement encaissement, Suivi suivi) {
        this.boutique = boutique;
        this.encaissement = encaissement;
        this.suivi = suivi;
    }

    @Operation(summary = "Afficher le catalogue et les frais de livraison")
    @GetMapping("/produits")
    public List<Boutique.Produit> produits() { return Boutique.CATALOGUE; }

    @Operation(summary = "Fixer le prix de la commande côté serveur")
    @PostMapping("/commandes")
    public Achat commander(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Selection choix) {
        return boutique.commander(UUID.fromString(jwt.getSubject()), choix.produit());
    }

    @Operation(summary = "Retrouver sa commande et la référence du paiement")
    @GetMapping("/commandes/{id}")
    public Achat commande(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return boutique.lire(UUID.fromString(jwt.getSubject()), id);
    }

    @Operation(summary = "Initier le paiement unique de la commande")
    @PostMapping("/commandes/{id}/paiement")
    public Resultat payer(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody DemandePaiement demande) {
        return encaissement.payer(UUID.fromString(jwt.getSubject()), id, demande.montant(), demande.carte(), jwt.getTokenValue());
    }

    @Operation(summary = "Transmettre le code à usage unique au Switch")
    @PostMapping("/transactions/{id}/otp")
    public Resultat confirmer(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Code otp) {
        return encaissement.confirmer(UUID.fromString(jwt.getSubject()), id, otp.code(), jwt.getTokenValue());
    }

    @Operation(summary = "Consulter la décision et prendre en compte une réponse tardive")
    @GetMapping("/transactions/{id}")
    public Resultat etat(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return suivi.consulter(id, UUID.fromString(jwt.getSubject()), null, jwt.getTokenValue());
    }
}
