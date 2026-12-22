package com.cartati.acquereur.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.security.GeneralSecurityException;
import com.cartati.acquereur.dto.Carte;

@Component
public class Empreinte {
    private final SecretKeySpec key;

    public Empreinte(@Value("${PAYMENT_FINGERPRINT_KEY}") String secret) {
        if (secret.length() < 32) throw new IllegalArgumentException("Clé d'idempotence trop courte");
        key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    public String calculer(UUID commande, long centimes, Carte carte) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            String message = commande + "|" + centimes + "|" + carte.numero() + "|" + carte.expiration();
            return HexFormat.of().formatHex(mac.doFinal(message.getBytes(StandardCharsets.US_ASCII)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Empreinte indisponible");
        }
    }
}
