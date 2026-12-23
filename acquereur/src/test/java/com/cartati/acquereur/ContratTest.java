package com.cartati.acquereur;

import com.cartati.acquereur.client.SwitchClient;
import com.cartati.acquereur.domain.*;
import com.cartati.acquereur.dto.Carte;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import static org.assertj.core.api.Assertions.*;

@EnabledIfSystemProperty(named = "cartati.contracts", matches = ".+")
class ContratTest {
    private final Path directory = Path.of(System.getProperty("cartati.contracts"));

    @SuppressWarnings("unchecked")
    private Map<String,Object> map(String file, String... path) throws Exception {
        var loader = new Yaml(new SafeConstructor(new LoaderOptions()));
        Map<String,Object> current = loader.load(Files.readString(directory.resolve(file+".yaml")));
        for (String part : path) current = (Map<String,Object>) current.get(part);
        return current;
    }

    @Test void champsObligatoiresEtFormats() throws Exception {
        var required = Map.of(
                "Carte", List.of("numero", "expiration"),
                "DemandeAutorisation", List.of("transactionId","montant","devise","typePaiement","carte","commercant","dateHeure"),
                "Commercant", List.of("id","nom","pays"),
                "SaisieOtp", List.of("code"),
                "ReponseAutorisation", List.of("transactionId","statut","dateHeure"),
                "Transaction", List.of("transactionId","statut","montant","devise","montantRembourse","typePaiement","commercantId","creeLe","majLe"),
                "DemandeRemboursement", List.of("remboursementId","montant"));
        for (var entry : required.entrySet()) {
            var schema = map("acquereur-switch","components","schemas",entry.getKey());
            assertThat(schema.get("required")).as(entry.getKey()).isInstanceOf(List.class);
            assertThat(((List<?>)schema.get("required")).stream().map(String::valueOf).toList())
                    .containsExactlyInAnyOrderElementsOf(entry.getValue());
        }
        assertThat(map("commun","components","schemas","DateHeure")).containsEntry("format","date-time");
        assertThat(map("commun","components","schemas","TransactionId")).containsEntry("format","uuid");
        assertThat(map("commun","components","schemas","Devise")).containsEntry("enum",List.of("MAD"));
        assertThat(map("acquereur-switch","components","schemas","DemandeAutorisation","properties","typePaiement"))
                .containsEntry("enum",Arrays.stream(Commande.Canal.values()).map(Enum::name).toList());
        assertThat(map("acquereur-switch","components","schemas","SaisieOtp","properties","code"))
                .containsEntry("pattern","^[0-9]{6}$");
        assertThat(map("acquereur-switch","components","schemas","DemandeRemboursement","properties","remboursementId"))
                .containsEntry("format","uuid");
    }

    @Test void schemasDuSwitch() throws Exception {
        var schemas = Map.of("Carte", Carte.class, "DemandeAutorisation", SwitchClient.Autorisation.class,
                "SaisieOtp", SwitchClient.Otp.class, "DemandeRemboursement", SwitchClient.Remboursement.class,
                "Commercant", SwitchClient.Commercant.class);
        for (var entry : schemas.entrySet()) {
            var properties = map("acquereur-switch","components","schemas",entry.getKey(),"properties");
            var names = Arrays.stream(entry.getValue().getRecordComponents()).map(c -> c.getName()).toList();
            assertThat(properties.keySet()).containsExactlyInAnyOrderElementsOf(names);
        }
        for (var schema : List.of("ReponseAutorisation","Transaction")) {
            var fields = map("acquereur-switch","components","schemas",schema,"properties");
            var response = Arrays.stream(SwitchClient.Reponse.class.getRecordComponents()).map(c -> c.getName()).toList();
            assertThat(response).containsAll(fields.keySet());
        }
        assertThat(map("commun","components","schemas","StatutTransaction").get("enum"))
                .isEqualTo(Arrays.stream(Statut.values()).map(Enum::name).toList());
        assertThat(map("commun","components","schemas","CodeRefus").get("enum"))
                .isEqualTo(Arrays.stream(Refus.values()).map(Enum::name).toList());
        assertThat(map("commun","components","schemas","Montant"))
                .containsEntry("type","integer").containsEntry("format","int64").containsEntry("minimum",1);
        var urls = map("acquereur-switch","paths");
        String prefix = "/api/switch/v1/";
        for (var suffix : List.of("autorisations","autorisations/{transactionId}/otp",
                "transactions/{transactionId}","transactions/{transactionId}/annulation",
                "transactions/{transactionId}/remboursements")) {
            String method = suffix.equals("transactions/{transactionId}") ? "get" : "post";
            assertThat(urls).containsKey(prefix + suffix);
            var responses = map("acquereur-switch","paths",prefix + suffix,method,"responses");
            assertThat(responses).containsKeys("200","401");
            if (method.equals("post")) assertThat(responses).containsKey("409");
            if (suffix.contains("{transactionId}")) assertThat(responses).containsKey("404");
            if (suffix.startsWith("autorisations") || suffix.endsWith("remboursements")) {
                assertThat(responses).containsKey("400");
            }
            String type = suffix.startsWith("autorisations") ? "ReponseAutorisation" : "Transaction";
            assertThat(map("acquereur-switch","paths",prefix + suffix,method,"responses","200",
                    "content","application/json","schema")).containsEntry("$ref","#/components/schemas/" + type);
        }
    }
}
