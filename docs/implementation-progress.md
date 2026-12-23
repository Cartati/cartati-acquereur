# Reprise de l'équipe A • 23 décembre 2026

**Prochaine action exacte.** Faire examiner par un administrateur le seul fichier .gitignore de la racine locale 4d5fcf1 du dépôt acquéreur. L'audit GitHub n'a trouvé aucune branche distante. Rida a autorisé la préparation locale de cette racine et l'isolement du JWT pour revue B/C. Toute publication, création de PR, transition Jira ou intervention sur le serveur nécessite encore l'accord correspondant.

## Où reprendre

- **Acquéreur** sur CRT-112-journal-final. Cette branche contient la pile complète. La racine locale est CRT-31-racine-locale. Les branches intermédiaires sont conservées pour isoler les diffs. Retrouver la référence exacte du dernier commit avec `git rev-parse --short CRT-112-journal-final`.
- **Socle** sur CRT-22-authentification-jwt à 661181f, qui reprend CRT-19. CRT-21 est indépendante, sur main à d340c70. Soumettre d'abord la [revue de CRT-19](pull-requests.md) une fois autorisée. Ne pas activer le JWT commun sans validation de B et C.
- **Autres dépôts** inspectés sans modification, Switch à 098f2b7, émetteur à 03a61fe, organisation à bfeefd2. Si une référence change, comparer les nouveaux contrats et routes avant de relancer la chaîne. Ne jamais remplacer des changements en cours.
- Les [bases des branches et propositions de PR](pull-requests.md) suivent l'historique Git. Les dépendances fonctionnelles et critères complets figurent dans [la matrice Jira](ticket-traceability.md). L'audit du 22 décembre a retrouvé CRT-18 « En cours » et les trente autres « À faire ». Aucun changement de statut effectué.

## État des 31 tickets

La colonne des dépendances donne les numéros CRT. « Tests locaux validés » désigne uniquement les contrôles cités, réalisés sur l'ensemble intégré localement. « Bloqué » identifie la partie nécessitant un contrat, un accès ou une décision extérieure. Seul CRT-18 a une fusion observée. Aucun ticket n'est déclaré officiellement terminé.

| Jira | Dépendances | Branches et commits | État local | Preuve disponible | Prochaine action |
|---|---|---|---|---|---|
| [CRT-31](https://reda24tkd.atlassian.net/browse/CRT-31) | 23 | CRT-31-racine-locale (4d5fcf1)<br>CRT-31-initialisation-acquereur (355e8e4) | Tests locaux validés | JAR, application Angular et lancement sur ports éphémères | Faire approuver la racine minimale par un administrateur |
| [CRT-21](https://reda24tkd.atlassian.net/browse/CRT-21) | 18 | CRT-21-conventions-services (2801ecb) | Implémenté localement | Relecture des conventions et diff propre | Soumettre les conventions communes |
| [CRT-97](https://reda24tkd.atlassian.net/browse/CRT-97) | 26,31 | CRT-97-integration-continue (dea934d) | Implémenté localement | Workflow analysé, commandes principales et images testées localement | Tester la CI distante et vérifier qu’un test rouge interdit la fusion |
| [CRT-94](https://reda24tkd.atlassian.net/browse/CRT-94) | 21,31 | CRT-94-conventions-acquereur (83bbbeb) | Tests locaux validés | Santé, springdoc, corrélation et erreurs HTTP | Relire contre CRT-21 |
| [CRT-18](https://reda24tkd.atlassian.net/browse/CRT-18) | — | CRT-18-correction-docker-compose (590b496 → main d340c70) | Fusionné | Compose config et login dans la chaîne locale | Recueillir les confirmations des sept membres |
| [CRT-19](https://reda24tkd.atlassian.net/browse/CRT-19) | 18 | CRT-19-correction-regles-roles (35896f2) | Tests locaux validés | 23 tests User dont neuf couples de rôles et trois profils de consultation | Faire relire le correctif par B et C et publier la note après accord |
| [CRT-25](https://reda24tkd.atlassian.net/browse/CRT-25) | 23 | CRT-25-environnement-commun (34c90b9) | Bloqué pour le serveur | Compose validé, procédure prête | Obtenir l’hôte, les habilitations et l’accord HTTPS |
| [CRT-38](https://reda24tkd.atlassian.net/browse/CRT-38) | 34,36,37 | CRT-38-regles-transverses (6d8b7cb) | Implémenté localement | Neuf règles et transitions rapprochées du contrat 0.2.0 | Faire signer les règles par A, B et C |
| [CRT-40](https://reda24tkd.atlassian.net/browse/CRT-40) | 42,43,50,86 | CRT-40-checkout (cc5a9a7) | Tests locaux validés | Luhn, formulaire, envoi unique, mobile | Rejouer avec un défi réel de C |
| [CRT-41](https://reda24tkd.atlassian.net/browse/CRT-41) | 40,52 | CRT-41-resultats (ee61217)<br>CRT-41-tests-ecrans (3baf1d1) | Tests locaux validés | Attente, refus, défi et décision dans Chrome | Valider le renvoi avec B et C |
| [CRT-42](https://reda24tkd.atlassian.net/browse/CRT-42) | 31,38 | CRT-42-transactions (b9ced6f) | Tests locaux validés | Création, UUID, centimes et transitions sur H2 et PostgreSQL | Valider la base et les traces communes |
| [CRT-43](https://reda24tkd.atlassian.net/browse/CRT-43) | 34,39,44,42 | CRT-43-client-switch (a668c38)<br>CRT-43-tests-de-contrat (1b72e9c) | Tests locaux validés | HTTP, contrat, GET et POST réels avec B à banque simulée | Rejouer avec les cinq opérations de B et un émetteur intégré |
| [CRT-22](https://reda24tkd.atlassian.net/browse/CRT-22) | 19 | CRT-22-authentification-jwt (e386ad0, 661181f) | Tests locaux validés | 23 tests User, deux Gateway, connexion sur cinq services | Obtenir la revue B/C des claims, de la migration et des routes |
| [CRT-27](https://reda24tkd.atlassian.net/browse/CRT-27) | 25,26,97 | CRT-27-deploiement (4e8549e) | Bloqué pour le serveur | Échec de santé et retour arrière simulés | Valider l’environnement GitHub et les accès avant tout essai distant |
| [CRT-86](https://reda24tkd.atlassian.net/browse/CRT-86) | 31 | CRT-86-design-system (a7e4b25) | Tests locaux validés | 30 paires de couleurs, compilation et images visibles | Décider du partage du thème avec B et C |
| [CRT-115](https://reda24tkd.atlassian.net/browse/CRT-115) | 86 | CRT-115-espace-commercant (8a0edd4) | Tests locaux validés | Tableau, historique, formulaires et vues comparées aux maquettes | Faire valider les variantes et les écarts Figma par l’équipe |
| [CRT-118](https://reda24tkd.atlassian.net/browse/CRT-118) | 87 | CRT-118-traductions (8cea545) | Tests locaux validés | Clés de traduction, centimes et compilation des trois langues | Relire les textes et harmoniser les clés interéquipes |
| [CRT-52](https://reda24tkd.atlassian.net/browse/CRT-52) | 43,53 | CRT-52-suivi-tardif (7d27eb7)<br>CRT-52-expiration-otp (43ab7bc) | Tests locaux validés | Délai HTTP, refus contradictoire, reversal doublé et défi tardif | Rejouer le mode panne de B et contrôler la compensation |
| [CRT-100](https://reda24tkd.atlassian.net/browse/CRT-100) | 42 | CRT-100-unicite-commandes (e0c62a1) | Tests locaux validés | Deux envois concurrents, un seul appel, conflit sur montant et rejeu via B | Vérifier le débit unique dans C |
| [CRT-89](https://reda24tkd.atlassian.net/browse/CRT-89) | 86,87 | CRT-89-preferences (81ca78d) | Tests locaux validés | Préférences, arabe et mode sombre | Vérifier l’accessibilité avec les utilisateurs |
| [CRT-124](https://reda24tkd.atlassian.net/browse/CRT-124) | 89 | CRT-124-entete (1065f8d) | Tests locaux validés | En-tête et Accept-Language vérifiés dans Chrome | Confirmer avec B et C le partage des préférences |
| [CRT-121](https://reda24tkd.atlassian.net/browse/CRT-121) | 88,118 | CRT-121-rtl (d59d252) | Tests locaux validés | Arabe à 390 px, sens RTL et absence de débordement sur les vues testées | Revoir les autres tailles et parcours au clavier |
| [CRT-63](https://reda24tkd.atlassian.net/browse/CRT-63) | 43,35 | CRT-63-terminal (40ab2e4) | Bloqué pour le QR | Session TPE carte, échéance 300 s, prix et rejeu | Valider la lecture du QR et le contrat de portefeuille avec B/C |
| [CRT-64](https://reda24tkd.atlassian.net/browse/CRT-64) | 42,22 | CRT-64-historique (4fa2ac2) | Tests locaux validés | Filtres et accès d’un tiers refusé, liste dans Chrome | Remplacer l’UUID configuré par les habilitations validées |
| [CRT-65](https://reda24tkd.atlassian.net/browse/CRT-65) | 64,103 | CRT-65-dialogue-remboursement (893f4fa) | Tests locaux validés | Contrôle du reste et demande partielle dans Chrome | Vérifier le crédit réel avec B et C |
| [CRT-103](https://reda24tkd.atlassian.net/browse/CRT-103) | 43,64 | CRT-103-remboursements (c4a3251) | Tests locaux validés | Cumul, plafond, concurrence et réservation incertaine | Valider l’API et le rapprochement des remboursements chez B |
| [CRT-66](https://reda24tkd.atlassian.net/browse/CRT-66) | 43,64 | CRT-66-annulation (33008fb) | Tests locaux validés | Rejeu, refus après capture et dialogue dans Chrome | Confirmer l’annulation sur le Switch intégré |
| [CRT-67](https://reda24tkd.atlassian.net/browse/CRT-67) | 64,103 | CRT-67-releves (df7c89b) | Tests locaux validés | Net, mouvements UTC, semaine et CSV | Valider la date de compensation et le rapprochement |
| [CRT-106](https://reda24tkd.atlassian.net/browse/CRT-106) | 31,97 | CRT-106-guide-de-lancement (4c7e9ce) | Implémenté localement | Guide, commandes utilisées et liens locaux vérifiés | Faire lancer le projet par un membre d’une autre équipe |
| [CRT-109](https://reda24tkd.atlassian.net/browse/CRT-109) | 38,43 | CRT-109-rapport-technique (b0ba889) | Implémenté localement | Rapport et diagrammes Mermaid présents | Faire relire et remettre au coordinateur au moins deux jours avant la remise |
| [CRT-112](https://reda24tkd.atlassian.net/browse/CRT-112) | — | CRT-112-suivi-initial (43083f5)<br>CRT-112-journal-final (pointe locale) | En cours | Journal du 22 et du 23, registre des 31 clés | Compléter avec les interventions et validations de chaque membre à chaque sprint |

## Vérifications reproductibles

Les [instructions](testing.md) détaillent les 30 scénarios et la frontière entre tests isolés et services intégrés. Dernier bilan local du 23 décembre, sauf indication différente.

| Périmètre | Résultat |
|---|---|
| Socle le 22 | 23 tests User sur CRT-19. Sur CRT-22, 23 User et 2 Gateway, avec clés éphémères |
| A | 24 tests H2 et les mêmes 24 tests sur PostgreSQL 16 via Testcontainers, zéro échec et zéro test ignoré avec cartati.contracts. Le test de délai OTP a d'abord échoué puis réussi après correction |
| Schémas | Égalité de l'export springdoc et du contrat versionné. Redocly minimal sur A sans avertissement. Sur le contrat du socle, quatre avertissements relevés le 22, contrat laissé intact |
| Angular | 4 tests Vitest, compilation production et 9 parcours Chrome réussis. API interceptée dans les tests navigateur. Contrôle visuel partiel des vues Figma, validation humaine en attente |
| Intégration | Cinq processus avec bases H2 et découverte Eureka. Login, restriction temporaire, changement de mot de passe, consultation et rejeu avec le même UUID. AUTORISEE et REFUSEE chez B avec banque simulée |
| Livraison | Deux images locales construites. Java 21, nginx -t et Compose config validés. Restauration simulée après échec de santé. Aucun déploiement, aucune exécution de GitHub Actions par cette session |

## Décisions à conserver

- L'acquéreur et le portail partagent le service 8083. Les routes métier passent par la Gateway. Un seul compte commerçant est habilité par configuration. Le port 8083 est aussi utilisé dans la version inspectée de C. Aligner le plan des ports avant l'intégration.
- A enregistre la commande et l'UUID avant l'appel HTTP. La clé d'idempotence reste liée à la commande et au contenu. Ne jamais répéter une autorisation à l'aveugle. L'OTP découvert sur GET est borné par majLe et l'instant de réception. Sans décision, conserver l'attente.
- Les consultations du navigateur sont bornées. Le suivi sans navigateur, les captures, la date de compensation et les remboursements ambigus nécessitent encore un mécanisme de rapprochement validé. Les relevés UTC reposent sur les transitions constatées par A.
- Les opérations OTP, annulation et remboursement manquent dans le Switch inspecté. La partie TPE carte fonctionne localement. Le QR du portefeuille reste indisponible en l'absence de schéma. Aucun événement Kafka ou protocole mobile inventé.
- L'intégration publique doit rester fermée jusqu'à validation des clés, des droits machine, de l'accès au Switch et du transport des seules données de test. Voir [sécurité](security.md) et [arbitrages](integration-switch.md).

Avant la prochaine intervention, lire `git status -sb` et `git log -1 --oneline` dans chaque dépôt pertinent. Mettre à jour ce suivi et le [journal IA](ai-journal.md) après chaque action significative, en distinguant l'observation locale, la revue et la validation distante.
