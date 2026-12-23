# Vérification et démonstration • équipe A

Les [commandes de lancement](../README.md) partent du dépôt acquéreur. Exécuter une seule suite Maven à la fois dans chaque dépôt. Les classes de test sont dans [acquereur/src/test](../acquereur/src/test/java/com/cartati/acquereur). Les exemples de carte et les saisies de test restent dans les tests. N'utiliser aucun moyen de paiement réel.

## Reproduire les contrôles

| Contrôle | Manipulation et preuve |
|---|---|
| Rôles et JWT | Dans le socle sur CRT-22-authentification-jwt, lancer `./mvnw -B -ntp verify`. Lire les compteurs Surefire de user-service et gateway-service. Le filtre reçoit des JWT signés avec une clé temporaire |
| API et H2 | Depuis acquereur, lancer `./mvnw -B -ntp verify -Dcartati.contracts=../../cartati-socle/contracts`. Sans ce paramètre, le test comparant les schémas est ignoré |
| PostgreSQL | Avec Docker local, répéter cette commande en ajoutant `-Dspring.config.additional-location=classpath:/application-pg.yml -Dapi.version=1.44`. Vérifier dans la ligne Flyway que le moteur est PostgreSQL 16. Testcontainers utilise une base éphémère |
| Contrats | Depuis la racine, lancer `python3 contracts/check.py` puis `npx --yes @redocly/cli@2.93.0 lint --extends=minimal acquereur/target/acquereur.json`. Le premier contrôle compare l'export springdoc au JSON versionné. Le test Java compare noms, types de montant, énumérations et chemins au contrat du socle. Il ne démontre pas que B implémente chaque route |
| Interface | Dans acquereur-app, lancer `npm ci && npm test && npm run build && npx playwright test`. Vitest vérifie composants, préférences, carte et centimes. [Playwright](../acquereur-app/e2e/payment.spec.ts) sert le build sur 127.0.0.1:4310 et intercepte les appels HTTP. Chrome local ou Chromium installé en CI. Ni traces ni vidéo ni captures de saisie |
| Chaîne locale | Avec les JAR du socle et de A construits et le clone de B disponible, lancer `python3 scripts/integration.py` depuis la racine. Prévoir cinq JVM et le JAR H2 2.2.224 dans le cache Maven. [Le script](../scripts/integration.py) compile B dans un répertoire temporaire et arrête uniquement ses propres processus |
| Livraison | Lancer `bash deploy/test-release.sh`. Le script simule la bonne version puis l'échec du contrôle de santé sur une autre version et vérifie la restauration. Voir le [guide de déploiement](deployment.md) pour Docker et les accès |

## Les 30 scénarios à rejouer en recette

La colonne de droite précise la preuve disponible localement. « Chaîne » signifie Gateway, User, Eureka, A et Switch B sur boucle locale. L'émetteur y est simulé chez B. « Service » désigne ParcoursTest avec persistance réelle et SwitchClient doublé. « Navigateur » désigne Playwright avec réponses contrôlées. Les lignes à compléter requièrent une opération supplémentaire ou une intégration externe. Aucun scénario bancaire avec C n'a été exécuté.

| N° | Action et résultat attendu | Couverture locale |
|---|---|---|
| 1 | Payer sans défi, attendre AUTORISEE et conserver l'UUID | Chaîne, consultation après 11 s |
| 2 | Saisir le code de test demandé et attendre la décision positive | Service, otpConfirmeParLeSwitch et navigateur. Vérification par C en attente |
| 3 | Soumettre un code incorrect et afficher OTP_INVALIDE sans nouvelle autorisation | Service, otpEtRefus et navigateur avec contrôle du motif et suppression de la saisie |
| 4 | Laisser expirer le défi, empêcher la soumission et attendre une décision bancaire | Service, defiDecouvertApresExpiration et navigateur avec une consultation sans envoi du code. Décision finale à confirmer avec B et C |
| 5 | Modifier le chiffre de contrôle, le mois ou le CVV et refuser la demande | PaiementTest, validation.spec.ts, formulaire vide dans le navigateur |
| 6 | Retourner SOLDE_INSUFFISANT et afficher le motif | SwitchClientTest via serveur HTTP et navigateur en arabe |
| 7 | Retourner CARTE_BLOQUEE et afficher le motif | Service, motifBlocageEtRejeuSansNouvelAppel et navigateur. Recette émetteur à compléter |
| 8 | Dépasser le délai de lecture. Conserver EN_ATTENTE sans nouvelle autorisation | Serveur HTTP retardé avec délai de test réduit et service |
| 9 | Consulter après une décision tardive. Refuser un changement ultérieur contradictoire | Service, autorisationTardiveEtRefusContradictoire |
| 10 | Après reversal chez B, constater ANNULEE et conserver l'UUID | Service, timeoutPuisReversal et navigateur. Reversal réel en attente |
| 11 | Cliquer deux fois ou rejouer la requête et observer un seul paiement | Navigateur et chaîne |
| 12 | Envoyer deux demandes identiques en parallèle. Vérifier un UUID et un seul appel sortant | Service, appelsConcurrents |
| 13 | Changer le montant sur la même commande. Attendre CONFLIT_IDEMPOTENCE | Service, appelsConcurrents |
| 14 | Annuler avant capture, confirmer ANNULEE, rejouer sans deuxième appel | Service, annulerAvantCapture et navigateur |
| 15 | Tenter d'annuler après capture. Refus local avant appel | Service, annulationApresCapture |
| 16 | Rembourser tout le solde, vérifier un reste nul | Service, cumulEtRejeu en deux opérations |
| 17 | Rembourser une partie. Vérifier le montant et le reste | Service et navigateur, contrôle du montant saisi |
| 18 | Confirmer deux remboursements partiels distincts et rejouer le premier | Service, cumulEtRejeu |
| 19 | Dépasser le solde d'un centime et refuser | Service, MONTANT_DEPASSE |
| 20 | Soumettre deux restitutions simultanées alors que la première est incertaine | Service, retourConcurrentEtIncertitude, un seul appel |
| 21 | Demander un objet appartenant à un tiers. Aucune donnée ne doit sortir | Service, historiqueIsole, validationEtIsolationHttp et annulerAvantCapture |
| 22 | Présenter un Bearer invalide et vérifier le refus avant transfert | Socle, IdentityFilterTest |
| 23 | Présenter un JWT signé expiré et vérifier le refus avant transfert | Socle, IdentityFilterTest |
| 24 | Fournir uniquement un en-tête d'identité. Attendre 401 | Chaîne sur users/me et MockMvc sur A |
| 25 | Utiliser une session de terminal à son échéance. Refuser le paiement | PaiementTest à 300 s, session TPE carte. QR mobile bloqué |
| 26 | Modifier le prix ou réutiliser la session de caisse. Refus ou même transaction | Service, terminalMontantEtUsageUnique. Anti-rejeu du jeton QR à définir |
| 27 | Capturer, rembourser partiellement puis rapprocher le net et le CSV du jour | Service, releveUtc. Rapprochement bancaire en attente |
| 28 | Créer un AGENT depuis un AGENT. Attendre 403 FORBIDDEN_OPERATION | Socle, matrice HTTP et test de régression |
| 29 | Créer un ADMIN depuis un AGENT. Attendre 403 FORBIDDEN_OPERATION | Socle, matrice HTTP |
| 30 | Créer un CLIENT depuis un AGENT. Vérifier la création | Socle, matrice HTTP |

## Démonstration devant le jury

1. Afficher la règle de création dans UserService et lancer RoleIntegrationTest. Expliquer pourquoi le contrôle est aussi dans le service. Montrer la suppression des en-têtes entrants et le contrôle du mot de passe temporaire.
2. Lancer le script d'intégration. Montrer les deux décisions et les rejeux. Ouvrir le [diagramme](rapport.md) pour suivre l'UUID et préciser que B simule C. Une autorisation réserve un montant, elle ne justifie aucune écriture de capture.
3. Montrer dans Playwright le double clic, le défi, le refus, le changement de langue et le passage au RTL. Expliquer la différence entre l'attente et un succès. Ne faire aucune capture pendant la saisie.
4. Avec les réponses de test du portail, montrer les filtres et les deux actions conditionnelles. Expliquer le calcul du net avec le cas releveUtc. Rejouer la concurrence sur PostgreSQL.
5. Démontrer le retour arrière hors ligne. Présenter les [décisions restant à prendre](integration-switch.md) avant une démonstration commune.

Pour la recette commune, relever la version de chaque service, l'heure UTC, le résultat attendu et observé et une référence de corrélation autorisée. Vérifier chez B et C le nombre de débits et de restitutions. Ne jamais copier les corps HTTP ni les jetons dans Jira.
