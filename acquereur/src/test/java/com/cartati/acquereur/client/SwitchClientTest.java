package com.cartati.acquereur.client;

import com.cartati.acquereur.domain.*;
import com.cartati.acquereur.dto.Carte;
import com.fasterxml.jackson.databind.*;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import org.slf4j.MDC;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.web.client.RestClient;

import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class SwitchClientTest {
    @Test void contratHttpEtLimite() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var discovery = mock(LoadBalancerClient.class);
        when(discovery.choose("switch-service")).thenReturn(new DefaultServiceInstance(
                "b","switch-service","127.0.0.1",server.getAddress().getPort(),false));
        var p = new Paiement(new Commande(UUID.randomUUID(),"A","PC",null,123,Instant.now()),
                "400000******0002","empreinte",Instant.now());
        var recu = new AtomicBoolean();
        var mapper = new ObjectMapper();
        server.createContext("/api/switch/v1/autorisations", exchange -> {
            var json = mapper.readTree(exchange.getRequestBody());
            recu.set(json.path("montant").asLong() == 123 && json.path("montant").isIntegralNumber()
                    && json.path("transactionId").asText().equals(p.id.toString())
                    && json.path("typePaiement").asText().equals("EN_LIGNE")
                    && json.path("carte").path("cvv").asText().length() == 3
                    && json.path("dateHeure").isTextual()
                    && "trace-test".equals(exchange.getRequestHeaders().getFirst("X-Correlation-Id")));
            byte[] data = mapper.writeValueAsBytes(Map.of("transactionId",p.id,"statut","REFUSEE",
                    "codeRefus","SOLDE_INSUFFISANT","dateHeure",Instant.now().toString()));
            exchange.getResponseHeaders().add("Content-Type","application/json");
            exchange.sendResponseHeaders(200, data.length);
            exchange.getResponseBody().write(data);
            exchange.close();
        });
        server.createContext("/api/switch/v1/transactions", exchange -> {
            try { Thread.sleep(600); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            exchange.close();
        });
        server.start();
        MDC.put("correlationId", "trace-test");
        var client = new SwitchClient(discovery, RestClient.builder(), Duration.ofSeconds(4));
        var court = new SwitchClient(discovery, RestClient.builder(), Duration.ofMillis(100));
        try {
            var r = client.autoriser(p,new Carte("4000000000000002","12/40","000"),"test");
            assertThat(recu).isTrue();
            r.verifier(p,false);
            assertThat(r.codeRefus()).isEqualTo(Refus.SOLDE_INSUFFISANT);
            assertThat(court.statut(p.id,"test")).isNull();
        } finally {
            MDC.clear();
            server.stop(0);
            client.fermer();
            court.fermer();
        }
    }
}
