package com.cartati.acquereur.web;

import com.cartati.acquereur.dto.Vues.Resultat;
import com.cartati.acquereur.security.Acces;
import com.cartati.acquereur.service.Annulations;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;

@RestController
@RequestMapping("/api/acquereur/v1/commercant/transactions")
public class AnnulationController {
    private final Annulations annulations;
    private final Acces acces;

    public AnnulationController(Annulations annulations, Acces acces) {
        this.annulations = annulations;
        this.acces = acces;
    }

    @Operation(summary = "Demander l’annulation d’une autorisation")
    @PostMapping("/{id}/annulation")
    public Resultat annuler(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return annulations.annuler(id, acces.commercant(jwt), jwt.getTokenValue());
    }
}
