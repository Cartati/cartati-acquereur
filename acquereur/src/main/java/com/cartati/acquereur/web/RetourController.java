package com.cartati.acquereur.web;

import com.cartati.acquereur.dto.Vues.Resultat;
import com.cartati.acquereur.security.Acces;
import com.cartati.acquereur.service.Retours;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/acquereur/v1/commercant/transactions")
public class RetourController {
    public record Demande(@NotNull UUID cle, @Positive long montant) {}
    private final Retours retours;
    private final Acces acces;

    public RetourController(Retours retours, Acces acces) {
        this.retours = retours;
        this.acces = acces;
    }

    @PostMapping("/{id}/remboursements")
    public Resultat rembourser(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Demande body) {
        return retours.rembourser(id, acces.commercant(jwt), body.cle(), body.montant(), jwt.getTokenValue());
    }
}
