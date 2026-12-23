package com.cartati.acquereur;

import com.cartati.acquereur.client.SwitchClient;
import com.cartati.acquereur.domain.*;
import com.cartati.acquereur.dto.*;
import com.cartati.acquereur.dto.Vues.Resultat;
import com.cartati.acquereur.exception.BusinessException;
import com.cartati.acquereur.repository.*;
import com.cartati.acquereur.service.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.test.context.TestPropertySource;

import static com.cartati.acquereur.domain.Statut.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestPropertySource(properties = "MERCHANT_USER_ID=00000000-0000-0000-0000-000000000001")
class ParcoursTest extends AcquereurApplicationTest {
    @MockBean SwitchClient client;
    @Autowired Boutique boutique;
    @Autowired Encaissement caisse;
    @Autowired Suivi suivi;
    @Autowired Paiements paiements;
    @Autowired Commandes commandes;
    UUID acheteur = UUID.randomUUID();
    UUID commande;
    Carte carte = new Carte("4000000000000002", "12/45", "000");
    String base = "/api/acquereur/v1";
    String marchand = "COM-0001";

    @BeforeEach void preparer() {
        commande = boutique.commander(acheteur,"ATLAS_PRO").commandeId();
    }

    SwitchClient.Reponse reponse(UUID id, Statut statut, long cumul) {
        return new SwitchClient.Reponse(id,statut,statut == REFUSEE ? Refus.OTP_INVALIDE : null,
                statut == AUTORISEE ? "ABC123" : null,carte.masque(),Instant.now(),850000L,"MAD",cumul,
                Commande.Canal.EN_LIGNE,marchand,Instant.now(),Instant.now());
    }

    Resultat payer() { return caisse.payer(acheteur,commande,850000,carte,"test"); }

    @Test void appelsConcurrents() throws Exception {
        var arrive = new CountDownLatch(1);
        var sortie = new CountDownLatch(1);
        when(client.autoriser(any(),any(),any())).thenAnswer(call -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            arrive.countDown();
            sortie.await(5, TimeUnit.SECONDS);
            return reponse(((Paiement)call.getArgument(0)).id,AUTORISEE,0);
        });
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var premier = executor.submit(this::payer);
            assertThat(arrive.await(5,TimeUnit.SECONDS)).isTrue();
            var second = payer();
            assertThat(second.statut()).isEqualTo(EN_ATTENTE);
            sortie.countDown();
            assertThat(premier.get().transactionId()).isEqualTo(second.transactionId());
            assertThat(payer().statut()).isEqualTo(AUTORISEE);
        }
        assertThatThrownBy(() -> caisse.payer(acheteur, commande, 850001, carte, "test"))
                .hasMessage("CONFLIT_IDEMPOTENCE");
        verify(client,times(1)).autoriser(any(),any(),any());
    }

    @Test void timeoutPuisReversal() {
        var p = payer();
        assertThat(p.statut()).isEqualTo(EN_ATTENTE);
        var entity = paiements.findById(p.transactionId()).orElseThrow();
        entity.consulterApres = Instant.EPOCH;
        paiements.saveAndFlush(entity);
        when(client.statut(entity.id,"test")).thenReturn(reponse(entity.id,ANNULEE,0));
        assertThat(suivi.consulter(entity.id,acheteur,null,"test").statut()).isEqualTo(ANNULEE);
        assertThat(payer().statut()).isEqualTo(ANNULEE);
        verify(client, times(1)).autoriser(any(),any(),any());
    }

    @Test void otpEtRefus() {
        when(client.autoriser(any(),any(),any())).thenAnswer(c -> reponse(((Paiement)c.getArgument(0)).id,OTP_REQUIS,0));
        var p = payer();
        assertThat(p.otpFin()).isAfter(Instant.now());
        when(client.otp(eq(p.transactionId()),any(),any())).thenReturn(reponse(p.transactionId(),REFUSEE,0));
        assertThat(caisse.confirmer(acheteur,p.transactionId(),"000000","test").codeRefus()).isEqualTo(Refus.OTP_INVALIDE);
        assertThatThrownBy(() -> caisse.confirmer(acheteur,p.transactionId(),"000000","test"))
                .isInstanceOf(BusinessException.class);
    }

    @Test void otpConfirmeParLeSwitch() {
        when(client.autoriser(any(),any(),any())).thenAnswer(c -> reponse(((Paiement)c.getArgument(0)).id,OTP_REQUIS,0));
        var id = payer().transactionId();
        when(client.otp(eq(id),any(),any())).thenReturn(reponse(id,AUTORISEE,0));
        var resultat = caisse.confirmer(acheteur,id,"000000","test");
        assertThat(resultat.statut()).isEqualTo(AUTORISEE);
        assertThat(resultat.operation()).isNull();
        assertThat(resultat.carteMasquee()).isEqualTo(carte.masque());
        assertThatThrownBy(() -> caisse.confirmer(acheteur,id,"000000","test")).hasMessage("OTP_INDISPONIBLE");
        verify(client).otp(eq(id),any(),any());
    }

    @Test void motifBlocageEtRejeuSansNouvelAppel() {
        when(client.autoriser(any(),any(),any())).thenAnswer(c -> new SwitchClient.Reponse(
                ((Paiement)c.getArgument(0)).id,REFUSEE,Refus.CARTE_BLOQUEE,null,carte.masque(),Instant.now(),
                null,null,null,null,null,null,null));
        var resultat = payer();
        assertThat(resultat.statut()).isEqualTo(REFUSEE);
        assertThat(payer().codeRefus()).isEqualTo(Refus.CARTE_BLOQUEE);
        verify(client).autoriser(any(),any(),any());
    }

    @Test void rejetteUneDecisionPourUneAutreTransaction() {
        when(client.autoriser(any(),any(),any())).thenReturn(reponse(UUID.randomUUID(),AUTORISEE,0));
        assertThatThrownBy(this::payer).hasMessage("REPONSE_INVALIDE");
        assertThat(payer().statut()).isEqualTo(EN_ATTENTE);
        verify(client).autoriser(any(),any(),any());
    }

    @Test void defiDecouvertApresExpiration() {
        var id = payer().transactionId();
        var paiement = paiements.findById(id).orElseThrow();
        paiement.consulterApres = Instant.EPOCH;
        paiements.saveAndFlush(paiement);
        var decision = Instant.now().minusSeconds(301).truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        // Un GET renvoie Transaction avec majLe, sans le champ dateHeure de ReponseAutorisation.
        var tardive = new SwitchClient.Reponse(id,OTP_REQUIS,null,null,carte.masque(),null,
                850000L,"MAD",0L,Commande.Canal.EN_LIGNE,marchand,decision,decision);
        when(client.statut(id,"test")).thenReturn(tardive);
        var resultat = suivi.consulter(id,acheteur,null,"test");
        assertThat(resultat.statut()).isEqualTo(OTP_REQUIS);
        assertThat(resultat.otpFin()).isEqualTo(decision.plusSeconds(300));
        assertThatThrownBy(() -> caisse.confirmer(acheteur,id,"000000","test")).hasMessage("OTP_INDISPONIBLE");
        verify(client,never()).otp(any(),any(),any());
        verify(client,never()).annuler(any(),any());
    }

    @Test void validationEtIsolationHttp() throws Exception {
        mvc.perform(get(base+"/commandes/"+commande).with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString()))))
                .andExpect(status().isNotFound());
        mvc.perform(post(base+"/commandes/"+commande+"/paiement").with(jwt().jwt(j -> j.subject(acheteur.toString())))
                .contentType("application/json").content("{\"montant\":1.25}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(get(base+"/commandes/"+commande).with(jwt().jwt(j -> j.subject(acheteur.toString()))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.montant").value(850000));
        verifyNoInteractions(client);
    }

    @Test void autorisationTardiveEtRefusContradictoire() {
        var p = payer();
        var entity = paiements.findById(p.transactionId()).orElseThrow();
        entity.consulterApres = Instant.EPOCH;
        paiements.saveAndFlush(entity);
        when(client.statut(entity.id,"test")).thenReturn(reponse(entity.id,AUTORISEE,0));
        assertThat(suivi.consulter(entity.id,acheteur,null,"test").statut()).isEqualTo(AUTORISEE);
        entity = paiements.findById(p.transactionId()).orElseThrow();
        entity.consulterApres = Instant.EPOCH;
        paiements.saveAndFlush(entity);
        when(client.statut(entity.id,"test")).thenReturn(reponse(entity.id,REFUSEE,0));
        assertThatThrownBy(() -> suivi.consulter(p.transactionId(),acheteur,null,"test")).hasMessage("TRANSITION_INTERDITE");
        assertThat(payer().statut()).isEqualTo(AUTORISEE);
    }

    @Autowired com.cartati.acquereur.merchant.Historique historique;

    @Test void historiqueIsole() throws Exception {
        var id = payer().transactionId();
        assertThat(historique.detail(marchand,id).historique()).hasSize(1);
        assertThatThrownBy(() -> historique.detail("autre",id)).hasMessage("NOT_FOUND");
        assertThat(historique.filtrer(marchand,null,null,EN_ATTENTE,id,0,5).total()).isEqualTo(1);
        assertThat(historique.filtrer("autre",null,null,null,null,0,5).total()).isZero();
        mvc.perform(get(base+"/commercant/transactions").with(jwt().jwt(j -> j.subject(acheteur.toString()).claim("role","CLIENT"))))
                .andExpect(status().isForbidden());
    }

    UUID autoriser() {
        when(client.autoriser(any(),any(),any())).thenAnswer(c -> reponse(((Paiement)c.getArgument(0)).id,AUTORISEE,0));
        return payer().transactionId();
    }

    UUID capturer() {
        UUID id = autoriser();
        var entity = paiements.findById(id).orElseThrow();
        entity.consulterApres = Instant.EPOCH;
        paiements.saveAndFlush(entity);
        when(client.statut(id,"test")).thenReturn(reponse(id,CAPTUREE,0));
        assertThat(suivi.consulter(id,null,marchand,"test").statut()).isEqualTo(CAPTUREE);
        return id;
    }

    @Autowired Annulations annulations;

    @Test void annulerAvantCapture() {
        var id = autoriser();
        when(client.annuler(id,"test")).thenReturn(reponse(id,ANNULEE,0));
        assertThatThrownBy(() -> annulations.annuler(id,"autre","test")).hasMessage("NOT_FOUND");
        for (int i=0; i<2; i++) assertThat(annulations.annuler(id,marchand,"test").statut()).isEqualTo(ANNULEE);
        verify(client).annuler(id,"test");
    }

    @Test void annulationApresCapture() {
        var id = capturer();
        assertThatThrownBy(() -> annulations.annuler(id,marchand,"test")).hasMessage("ANNULATION_INTERDITE");
        verify(client,never()).annuler(any(),any());
    }

    @Autowired Retours retours;

    @Test void cumulEtRejeu() {
        var id = capturer();
        UUID cle = UUID.randomUUID();
        when(client.rembourser(eq(id),any(),any())).thenReturn(reponse(id,REMBOURSEE,300000),reponse(id,REMBOURSEE,850000));
        for (int i=0; i<2; i++) {
            assertThat(retours.rembourser(id,marchand,cle,300000,"test").montantRembourse()).isEqualTo(300000);
        }
        assertThatThrownBy(() -> retours.rembourser(id,marchand,cle,2,"test")).hasMessage("CONFLIT_IDEMPOTENCE");
        assertThatThrownBy(() -> retours.rembourser(id,marchand,UUID.randomUUID(),550001,"test")).hasMessage("MONTANT_DEPASSE");
        assertThat(retours.rembourser(id,marchand,UUID.randomUUID(),550000,"test").montantRembourse()).isEqualTo(850000);
        verify(client,times(2)).rembourser(any(),any(),any());
    }

    @Test void retourConcurrentEtIncertitude() throws Exception {
        var id = capturer();
        var arrive = new CountDownLatch(1);
        var sortie = new CountDownLatch(1);
        when(client.rembourser(any(),any(),any())).thenAnswer(call -> {
            arrive.countDown();
            sortie.await(5,TimeUnit.SECONDS);
            return null;
        });
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var premier = executor.submit(() -> retours.rembourser(id,marchand,UUID.randomUUID(),600000,"test"));
            assertThat(arrive.await(5,TimeUnit.SECONDS)).isTrue();
            assertThatThrownBy(() -> retours.rembourser(id,marchand,UUID.randomUUID(),600000,"test"))
                    .hasMessage("REMBOURSEMENT_INTERDIT");
            sortie.countDown();
            assertThat(premier.get().montantRembourse()).isZero();
        }
        verify(client).rembourser(any(),any(),any());
    }

    @Autowired com.cartati.acquereur.merchant.Releves releves;

    @Test void releveUtc() {
        var date = LocalDate.now(ZoneOffset.UTC);
        var avant = releves.jour(marchand,date);
        var id = capturer();
        when(client.rembourser(eq(id),any(),any())).thenReturn(reponse(id,REMBOURSEE,12000));
        retours.rembourser(id,marchand,UUID.randomUUID(),12000,"test");
        var jour = releves.jour(marchand,date);
        assertThat(jour.net()-avant.net()).isEqualTo(838000);
        assertThat(jour.csv()).contains("CAPTUREE","REMBOURSEE");
        assertThat(releves.jour("autre",date).totaux()).isEmpty();
        assertThat(releves.semaine(marchand,date).jours()).hasSize(7);
    }

    @Test void terminalMontantEtUsageUnique() {
        var session = commandes.save(new Commande(acheteur,marchand,"TPE","TPE-01",220,Instant.now()));
        assertThatThrownBy(() -> caisse.payer(acheteur,session.id,221,carte,"test")).hasMessage("MONTANT_INCORRECT");
        var tpe = caisse.payer(acheteur,session.id,220,carte,"test");
        assertThat(tpe.typePaiement()).isEqualTo(Commande.Canal.TPE);
        assertThat(caisse.payer(acheteur,session.id,220,carte,"test").transactionId()).isEqualTo(tpe.transactionId());
        verify(client).autoriser(any(),any(),any());
    }
}
