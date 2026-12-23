package com.cartati.acquereur.web;

import com.cartati.acquereur.domain.Statut;
import com.cartati.acquereur.dto.Vues.Resultat;
import com.cartati.acquereur.merchant.Historique;
import com.cartati.acquereur.security.Acces;
import com.cartati.acquereur.service.Suivi;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/acquereur/v1/commercant/transactions")
public class MarchandController {
    private final Acces acces;
    private final Historique historique;
    private final Suivi suivi;

    public MarchandController(Acces acces, Historique historique, Suivi suivi) {
        this.acces = acces;
        this.historique = historique;
        this.suivi = suivi;
    }

    @Operation(summary = "Filtrer les transactions du commerçant connecté")
    @GetMapping
    public Historique.Liste liste(@AuthenticationPrincipal Jwt jwt, @RequestParam(required=false) LocalDate du,
            @RequestParam(required=false) LocalDate au, @RequestParam(required=false) Statut statut,
            @RequestParam(required=false) UUID reference, @RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="10") int taille) {
        return historique.filtrer(acces.commercant(jwt), du, au, statut, reference, page, taille);
    }

    @Operation(summary = "Lire les étapes d’un paiement du commerçant")
    @GetMapping("/{id}")
    public Historique.Detail detail(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return historique.detail(acces.commercant(jwt), id);
    }

    @Operation(summary = "Actualiser une transaction depuis le journal du Switch")
    @PostMapping("/{id}/actualisation")
    public Resultat verifier(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return suivi.consulter(id, null, acces.commercant(jwt), jwt.getTokenValue());
    }
}
