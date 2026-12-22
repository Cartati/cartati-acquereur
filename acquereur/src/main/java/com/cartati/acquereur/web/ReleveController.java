package com.cartati.acquereur.web;

import com.cartati.acquereur.security.Acces;
import com.cartati.acquereur.merchant.Releves;
import java.time.LocalDate;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/acquereur/v1/commercant")
public class ReleveController {
    private final Acces acces;
    private final Releves releves;

    public ReleveController(Acces acces, Releves releves) {
        this.acces = acces;
        this.releves = releves;
    }

    @GetMapping("/releves/{date}")
    public Releves.Jour jour(@AuthenticationPrincipal Jwt jwt, @PathVariable LocalDate date) {
        return releves.jour(acces.commercant(jwt), date);
    }

    @GetMapping(value = "/releves/{date}/csv", produces = "text/csv")
    public ResponseEntity<String> csv(@AuthenticationPrincipal Jwt jwt, @PathVariable LocalDate date) {
        return ResponseEntity.ok().header("Content-Disposition", "attachment; filename=releve-" + date + ".csv")
                .body(jour(jwt,date).csv());
    }

    @GetMapping("/dashboard/{date}")
    public Releves.Semaine semaine(@AuthenticationPrincipal Jwt jwt, @PathVariable LocalDate date) {
        return releves.semaine(acces.commercant(jwt), date);
    }
}
