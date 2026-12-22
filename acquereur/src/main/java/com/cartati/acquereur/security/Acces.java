package com.cartati.acquereur.security;

import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import com.cartati.acquereur.exception.BusinessException;

@Component
public class Acces {
    private final UUID responsable;
    private final String marchand;

    public Acces(@Value("${MERCHANT_USER_ID:}") String responsable,
                 @Value("${MERCHANT_ID:COM-0001}") String marchand) {
        this.responsable = responsable.isBlank() ? null : UUID.fromString(responsable);
        this.marchand = marchand;
    }

    public String boutique() { return marchand; }

    public String commercant(Jwt jwt) {
        if (UUID.fromString(jwt.getSubject()).equals(responsable)
                && Set.of("CLIENT", "AGENT").contains(jwt.getClaimAsString("role"))) return marchand;
        throw new BusinessException(HttpStatus.FORBIDDEN, "FORBIDDEN_OPERATION");
    }
}
