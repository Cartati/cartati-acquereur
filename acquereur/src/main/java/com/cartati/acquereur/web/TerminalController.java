package com.cartati.acquereur.web;

import com.cartati.acquereur.domain.Commande;
import com.cartati.acquereur.dto.Vues.Achat;
import com.cartati.acquereur.repository.Commandes;
import com.cartati.acquereur.security.Acces;
import java.time.Clock;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;

@RestController
@RequestMapping("/api/acquereur/v1/commercant/terminal")
public class TerminalController {
    private final Commandes commandes;
    private final Acces acces;
    private final Clock clock;
    public record Session(@Positive @Max(9007199254740991L) long montant) {}

    public TerminalController(Commandes commandes, Acces acces, Clock clock) {
        this.commandes = commandes;
        this.acces = acces;
        this.clock = clock;
    }

    @Operation(summary = "Ouvrir une session éphémère de terminal")
    @PostMapping
    public Achat ouvrir(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Session session) {
        var commande = new Commande(UUID.fromString(jwt.getSubject()), acces.commercant(jwt),
                "TPE", "TPE-01", session.montant(), clock.instant());
        return new Achat(commandes.save(commande), null);
    }
}
