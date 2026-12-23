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
            assertThat(map("acquereur-switch","paths",prefix + suffix,method,"responses")).containsKey("200");
        }
    }
}
