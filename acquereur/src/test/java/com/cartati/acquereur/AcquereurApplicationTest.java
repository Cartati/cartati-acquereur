package com.cartati.acquereur;

import java.util.*;
import java.security.KeyPairGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.*;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("test")
class AcquereurApplicationTest {
    @Autowired MockMvc mvc;

    @DynamicPropertySource
    static void keys(DynamicPropertyRegistry props) throws Exception {
        props.add("PAYMENT_FINGERPRINT_KEY", () -> UUID.randomUUID().toString());
        var pair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        props.add("JWT_PUBLIC_KEY", () -> Base64.getEncoder().encodeToString(pair.getPublic().getEncoded()));
    }

    @Test
    void santeDocumentationEtIdentite() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        var doc = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.DemandeRetour.properties.cle.format").value("uuid"))
                .andExpect(jsonPath("$.components.schemas.DemandePaiement.properties.carte").exists())
                .andReturn().getResponse().getContentAsByteArray();
        java.nio.file.Files.write(java.nio.file.Path.of("target/acquereur.json"), doc);
        mvc.perform(get("/api/acquereur/v1/commandes").header("X-User-Id", UUID.randomUUID())
                        .header("X-Correlation-Id", "audit-1"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(header().string("X-Correlation-Id", "audit-1"));
    }
}
