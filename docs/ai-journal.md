# Journal IA • équipe A

## 22 décembre 2026 • CRT-18, 19, 21, 22, 31, 112

Rida a demandé un audit et l'implémentation du périmètre A avec conservation des travaux. Codex a lu les PDF locaux, le brief, Jira par JQL (recherche globale Rovo hors quota), Figma et les cinq dépôts. Voir la matrice et le suivi pour chaque fichier, branche, résultat et limite. Aucune transition ou publication.

- CRT-18 reste fusionné. Compose validé avec config --quiet. Aucune confirmation des sept membres trouvée. CRT-19 conserve le correctif et le test fournis. Ajout du refus CLIENT dans le service et d'une matrice HTTP en H2. Mockito ne pouvait pas s'attacher dans le bac à sable. Deux exécutions hors bac ont réussi, 23 tests. La phase rouge antérieure est rapportée par Rida.
- CRT-21 complète le document existant. CRT-22 sur base CRT-19 utilise un module de vérification commun et des clés éphémères en test. La suite Maven passe avec 23 tests User et 2 Gateway. À valider par B et C. La connexion est à refaire après le changement de mot de passe.
- CRT-31 • Rida a accepté une racine locale minimale et une branche JWT isolée. Angular 21 avec PrimeNG, un service avec Flyway, aucun port supplémentaire. Vérifications initiales Maven (1), Angular (1) et compilation production réussies. Le module provisoire de démarrage sera remplacé par les écrans Figma.
- Seules les deux décisions explicites ci-dessus constituent un retour humain sur les choix proposés dans cette session. Les membres doivent compléter le journal avec leurs vérifications et corrections à chaque sprint.

## 22 décembre 2026 • paiement et persistance

Demande de Rida, poursuivre le parcours acquéreur en respectant les contrats du socle, les rôles de B et C, la sécurité et l'idempotence. Les branches et identifiants de commit sont dans le [suivi](implementation-progress.md). Le diff exact de chaque étape est consultable avec `git show --stat` suivi de son identifiant.

| Tickets | Contribution de Codex et fichiers | Choix conservé, correction ou limite |
|---|---|---|
| CRT-94, CRT-42 | Dans acquereur, config, security, exception, domain, dto, repository et migrations Flyway | Vérification locale du JWT du socle, MDC, ProblemDetail, UUID et conversion exacte centimes/MAD. Le numéro reste masqué en base |
| CRT-43, CRT-100 | SwitchClient, Empreinte, Encaissement, contrôleurs et tests | Réserver par commande avant le POST. Conserver l'UUID en cas de double clic. Ne pas conserver le CVV ou le code OTP. Les cinq chemins du contrat sont représentés chez A |
| CRT-52 | Suivi et ParcoursTest | Borner les appels et lire le statut sans répéter le débit. Garder la confirmation du reversal du ressort de B |
| CRT-64, CRT-66, CRT-103 | merchant, Annulations, Retours et deuxième migration | Dériver le commerçant côté serveur. Bloquer un nouveau remboursement tant que le premier est incertain. Contrôler le cumul et la capture |
| CRT-67, CRT-63 | Releves, historique des états, Commande et terminal | Jour UTC de constat. TPE carte expirant en cinq minutes. Écarter tout QR fictif dans l'attente du contrat du portefeuille |

Résultats du 22. Le parcours a atteint 18 tests H2 réussis. Une première exécution sur les cinq JAR locaux a produit une autorisation, un refus, une consultation et le même identifiant au rejeu. L'archive temporaire du Switch 098f2b7 utilise sa banque simulée. L'OTP et les mouvements après autorisation restent testés avec des doublures. Aucun membre de B ou C n'a validé ces résultats dans cette session.

## 22 décembre 2026 • interfaces

Demande de Rida, reprendre les maquettes de la boutique et du commerçant et conserver les variantes françaises, anglaises, arabes, sombres et mobiles. Codex a consulté les écrans et leurs variantes dans Figma, notamment les nœuds 8:2, 12:156, 14:2, 19:302 et 20:593.

- CRT-86, CRT-118, CRT-89 et CRT-124. Dans acquereur-app, tokens.css, composants shared, core, traductions et ressources graphiques. Reprise de 30 paires de couleurs, thèmes PrimeNG, polices et préférences. La langue voyage dans Accept-Language. Le thème reste local pour éviter un en-tête sans contrat.
- CRT-40 et CRT-41. Dans features/payment, validation et nettoyage du formulaire, défi OTP, décompte et consultations bornées. Un succès exige une décision positive. Le renvoi du code ne possède aucune route approuvée.
- CRT-65, CRT-115 et CRT-121. Espace commerçant, historique, dialogue de remboursement, relevés et adaptation RTL. Le premier passage Playwright a révélé trois échecs. Les formulaires concernés empêchent désormais la soumission HTML native, qui interrompait le parcours Angular.

Vitest a validé quatre tests. Compilation réussie et six scénarios Playwright réussis après correction. Comparaison visuelle par Codex avec Figma pour le paiement, le tableau de bord et l'arabe sur téléphone. Cette vérification partielle ne remplace pas la revue par les auteurs des maquettes.

## 22 et 23 décembre 2026 • CRT-97, CRT-25 et CRT-27

Demande de Rida, préparer les images, la CI et la livraison sans modifier le serveur commun. Codex a préparé les Dockerfiles, la configuration Nginx, le workflow GitHub Actions, compose.yaml, deploy et docs/deployment.md. Les images sont prévues après fusion sur main et l'accès à l'environnement est conditionné à une approbation.

Le premier essai avec spring.profiles.include a gardé H2. La vérification de la ligne Flyway a permis de corriger la commande avec spring.config.additional-location et de confirmer PostgreSQL 16 via Testcontainers. Le contrôle de conformité du contrat commun a porté la suite à 19 tests. Le validateur Redocly a signalé quatre avertissements sur le contrat du socle laissé inchangé. Après ajout des descriptions de l'API de A, le contrôle minimal de l'export de A passe sans avertissement. Le script de livraison testé avec des commandes factices restaure la version précédente après un échec de santé. Aucun accès au serveur, essai rouge sur GitHub ou envoi d'image.

## 23 décembre 2026 • CRT-38, CRT-109, CRT-106 et CRT-22

Demande de Rida, rendre le travail reproductible et explicable pour la soutenance. Codex a rédigé business-rules.md, integration-switch.md, rapport.md, README.md, security.md et testing.md. Les documents détaillent les arbitrages, les alternatives, les diagrammes, les 30 cas de recette et les limites du Switch. Le script scripts/integration.py a reproduit l'essai local à cinq services avec clés et comptes de test éphémères. Le README du socle a été corrigé pour empêcher le chargement de variables vides après la génération des clés. Le bloc de génération a été exécuté sans afficher les valeurs. La recette par un autre membre et la remise du rapport restent à effectuer.

## 23 décembre 2026 • CRT-52, CRT-43, CRT-41 et CRT-112

À la reprise demandée par Rida, Codex a vérifié l'expiration des décisions tardives et complété la recette.

- Dans ParcoursTest, le nouveau test de défi déjà expiré a échoué une première fois. Le GET contient majLe et la réponse d'autorisation contient dateHeure. Suivi utilise désormais l'instant adapté et borne le délai local. La première suite H2 corrigée passe à 20 tests.
- ContratTest vérifie aussi les champs obligatoires, les formats et les codes HTTP. ParcoursTest couvre l'OTP confirmé, le motif de blocage au rejeu et le rejet d'un autre UUID. Les 24 tests finaux ont réussi sur chacun des deux moteurs, H2 et PostgreSQL 16, sans test ignoré. L'export OpenAPI correspond au JSON versionné.
- Dans e2e/payment.spec.ts, ajout des cas de défi expiré, de code incorrect et de carte bloquée. La compilation Angular, les quatre tests Vitest et les neuf parcours Chrome réussissent. Le navigateur intercepte les appels API dans ces scénarios. Les images reconstruites passent les contrôles Java 21, nginx -t et Compose config.
- La chaîne locale des cinq services a été relancée après la correction OTP avec le JAR final de A. Les deux cas AUTORISEE et REFUSEE et leur rejeu sont passés. Ces deux cas ne déclenchent aucun OTP chez B.
- Les brouillons de PR, les bases Git, les preuves et les suites à donner sont dans pull-requests.md et implementation-progress.md. Contrôle des liens locaux et de la correspondance des 31 clés. Aucun changement Jira, push, ouverture de PR, diffusion des clés ou déploiement.

Les vérifications ci-dessus sont celles de Codex. Les indications de phase rouge antérieure sur CRT-19 proviennent de Rida. Aucune validation humaine supplémentaire, signature des trois équipes ou remise du rapport n'a été observée. Chaque contributeur doit compléter ce journal avec ses propres demandes, modifications, essais et décisions à la fin du sprint concerné.
