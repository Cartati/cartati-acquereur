package com.cartati.acquereur.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.*;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;
import org.springdoc.core.customizers.OpenApiCustomizer;
import io.swagger.v3.oas.models.media.*;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.Map;

@Configuration
@OpenAPIDefinition(info = @Info(title = "CARTATI • Acquéreur", version = "1.0.0",
        description = "API de la boutique et du commerçant. Les montants sont en centimes MAD et les dates en UTC."),
        servers = @Server(url = "/", description = "Gateway CARTATI"),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
    @Bean
    OpenApiCustomizer problemes() {
        return api -> {
            var erreur = new ObjectSchema();
            erreur.addProperty("type", new StringSchema());
            erreur.addProperty("status", new IntegerSchema());
            erreur.addProperty("title", new StringSchema());
            erreur.addProperty("code", new StringSchema());
            erreur.addProperty("transactionId", new UUIDSchema());
            erreur.setRequired(java.util.List.of("type", "title", "status", "code"));
            api.getComponents().addSchemas("Erreur", erreur);
            var codes = Map.of("400", "Données invalides", "401", "Jeton absent ou invalide",
                    "403", "Accès interdit", "404", "Ressource inconnue", "409", "Opération en conflit",
                    "502", "Réponse Switch invalide", "503", "Switch indisponible");
            api.getPaths().values().forEach(path -> path.readOperations().forEach(operation -> {
                var success = operation.getResponses().get("200");
                if (success != null && success.getContent() != null && success.getContent().containsKey("*/*")) {
                    success.getContent().addMediaType("application/json", success.getContent().remove("*/*"));
                }
                codes.forEach((status, label) -> operation.getResponses().addApiResponse(status,
                        new ApiResponse().description(label).content(new Content().addMediaType(
                                "application/problem+json", new MediaType().schema(new Schema<>().$ref("#/components/schemas/Erreur"))))));
            }));
        };
    }
}
