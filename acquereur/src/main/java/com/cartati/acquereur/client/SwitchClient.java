package com.cartati.acquereur.client;

import com.cartati.acquereur.domain.*;
import com.cartati.acquereur.dto.Carte;
import com.cartati.acquereur.exception.BusinessException;
import io.github.resilience4j.timelimiter.*;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.*;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import jakarta.annotation.PreDestroy;
import java.net.http.HttpClient;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

@Component
public class SwitchClient {
    public record Commercant(String id, String nom, String pays) {}
    public record Autorisation(UUID transactionId, long montant, String devise, Commande.Canal typePaiement,
                               Carte carte, Commercant commercant, @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING) Instant dateHeure) {}
    public record Otp(String code) {
        @Override public String toString() { return "Otp[protégé]"; }
    }
    public record Remboursement(UUID remboursementId, long montant) {}
    public record Reponse(UUID transactionId, Statut statut, Refus codeRefus, String numeroAutorisation,
                          String carteMasquee, Instant dateHeure, Long montant, String devise,
                          Long montantRembourse, Commande.Canal typePaiement, String commercantId,
                          Instant creeLe, Instant majLe) {
        public void verifier(Paiement p, boolean detail) {
            if (!p.id.equals(transactionId) || statut == null || (statut == Statut.REFUSEE) != (codeRefus != null)
                    || (numeroAutorisation != null && !numeroAutorisation.matches("[0-9A-Z]{6}"))
                    || (carteMasquee != null && !carteMasquee.equals(p.carteMasquee))
                    || (!detail && (dateHeure == null || !Statut.EN_ATTENTE.permet(statut) && statut != Statut.EN_ATTENTE
                    || statut == Statut.ANNULEE))
                    || (detail && (creeLe == null || majLe == null || montantRembourse == null || montant == null
                    || montantRembourse < 0 || montantRembourse > montant || montant != Argent.centimes(p.commande.montant)
                    || !p.commande.commercant.equals(commercantId) || !"MAD".equals(devise)
                    || p.commande.canal != typePaiement))) {
                throw new BusinessException(HttpStatus.BAD_GATEWAY, "REPONSE_INVALIDE");
            }
        }
    }

    private final LoadBalancerClient discovery;
    private final RestClient http;
    private final TimeLimiter limite;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public SwitchClient(LoadBalancerClient discovery, RestClient.Builder builder,
                        @Value("${cartati.delai:10s}") Duration delai) {
        this.discovery = discovery;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2)).followRedirects(HttpClient.Redirect.NEVER).build());
        factory.setReadTimeout(delai);
        this.http = builder.requestFactory(factory).build();
        this.limite = TimeLimiter.of(delai);
    }

    @PreDestroy void fermer() { executor.close(); }

    public Reponse autoriser(Paiement p, Carte carte, String token) {
        return appel("/autorisations", new Autorisation(p.id, Argent.centimes(p.commande.montant), "MAD",
                p.commande.canal, carte, new Commercant(p.commande.commercant, "Atlas Informatique", "MA"), p.creeLe), token);
    }

    public Reponse otp(UUID id, String code, String token) {
        return appel("/autorisations/" + id + "/otp", new Otp(code), token);
    }

    public Reponse statut(UUID id, String token) {
        return appel("/transactions/" + id, null, token);
    }

    public Reponse annuler(UUID id, String token) {
        return appel("/transactions/" + id + "/annulation", Map.of(), token);
    }

    public Reponse rembourser(UUID id, Remboursement demande, String token) {
        return appel("/transactions/" + id + "/remboursements", demande, token);
    }

    private Reponse appel(String path, Object body, String token) {
        var contexte = MDC.getCopyOfContextMap();
        try {
            return limite.executeFutureSupplier(() -> executor.submit(() -> {
                if (contexte != null) MDC.setContextMap(contexte);
                try {
                    var instance = discovery.choose("switch-service");
                    if (instance == null) throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "SWITCH_ABSENT");
                    var request = http.method(body == null ? HttpMethod.GET : HttpMethod.POST)
                            .uri(instance.getUri().resolve("/api/switch/v1" + path))
                            .headers(h -> {
                                h.setBearerAuth(token);
                                h.set("X-Correlation-Id", MDC.get("correlationId"));
                            });
                    if (body != null) request.contentType(MediaType.APPLICATION_JSON).body(body);
                    return request.retrieve().body(Reponse.class);
                } finally {
                    MDC.clear();
                }
            }));
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().value() == 409) throw BusinessException.conflict("CONFLIT_SWITCH");
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "ERREUR_SWITCH");
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            LoggerFactory.getLogger(SwitchClient.class).warn("Décision inconnue ({})", e.getClass().getSimpleName());
            return null;
        }
    }
}
