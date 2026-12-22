package com.cartati.acquereur.dto;

import com.cartati.acquereur.exception.BusinessException;
import java.time.*;
import jakarta.validation.constraints.*;

public record Carte(@NotNull @Pattern(regexp = "[0-9]{13,19}") String numero,
                    @NotNull @Pattern(regexp = "(0[1-9]|1[0-2])/[0-9]{2}") String expiration,
                    @NotNull @Pattern(regexp = "[0-9]{3}") String cvv) {
    public void verifier(Clock clock) {
        if (numero == null || !numero.matches("[0-9]{13,19}") || numero.matches("0+")
                || expiration == null || !expiration.matches("(0[1-9]|1[0-2])/[0-9]{2}")
                || cvv == null || !cvv.matches("[0-9]{3}")) throw BusinessException.invalid();
        int somme = 0;
        boolean doubler = false;
        for (int i = numero.length() - 1; i >= 0; --i) {
            int n = numero.charAt(i) - '0';
            if (doubler) n *= 2;
            somme += n > 9 ? n - 9 : n;
            doubler = !doubler;
        }
        var fin = YearMonth.of(2000 + Integer.parseInt(expiration.substring(3)), Integer.parseInt(expiration.substring(0, 2)));
        if (somme % 10 != 0 || fin.isBefore(YearMonth.now(clock))) throw BusinessException.invalid();
    }

    public String masque() {
        return numero.substring(0, 6) + "*".repeat(numero.length() - 10) + numero.substring(numero.length() - 4);
    }

    @Override public String toString() { return "Carte[protégée]"; }
}
