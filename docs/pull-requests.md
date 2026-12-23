# Propositions de revue • 23 décembre 2026

Brouillons locaux. Les titres reprennent les changements à examiner. Pour chaque proposition, joindre la ligne du [suivi](implementation-progress.md), le [critère Jira](ticket-traceability.md), les commandes de [test](testing.md) et les points encore ouverts. Les résultats cumulés correspondent au sommet de la pile. Rejouer les contrôles sur chaque tête effectivement soumise. Les contrôles distants et les approbations ne sont pas acquis.

## Socle

### CRT-19 limiter les créations par un agent aux clients et vérifier les droits HTTP

Base main à d340c70. Branche CRT-19-correction-regles-roles, commit 35896f2.

**Problème.** Un agent pouvait créer un autre agent. Ce droit aurait permis d'étendre les privilèges sans passer par un administrateur. La règle doit aussi protéger les appels directs au service.

**Modification.** Conserver le test de régression `agent_cannot_create_an_agent` et le correctif déjà présents à l'ouverture. Interdire la création par un CLIENT dans le service. Vérifier avec MockMvc les neuf couples créateur et rôle demandé, le format ProblemDetail et l'absence d'écriture en cas de refus.

**Preuve.** Le demandeur a fourni le résultat rouge avant correction. La suite de la branche corrigée compte 23 tests réussis. Le test de régression contrôle aussi que le dépôt ne sauvegarde rien. Pour le reproduire depuis le socle, lancer `./mvnw -B -ntp verify` sur cette branche.

**Note proposée pour Jira après accord.** Relecture de UserController, CurrentUserProvider et UserService. La matrice suivante concerne les comptes actifs dont le changement de mot de passe a été effectué. Les deux créations interdites pour un AGENT renvoient 403 et FORBIDDEN_OPERATION. Une création autorisée renvoie 201.

| Opération | ADMIN | AGENT | CLIENT |
|---|---|---|---|
| Créer un ADMIN | Oui | Non | Non |
| Créer un AGENT | Oui | Non | Non |
| Créer un CLIENT | Oui | Oui | Non |
| Lister les utilisateurs | Oui | Non | Non |
| Consulter par identifiant | Oui | Oui | Non |
| Consulter son profil par /me | Oui | Oui | Oui |
| Bloquer un autre compte | Oui | Non | Non |
| Se bloquer soi-même | Non | Non | Non |

Le blocage est vérifié lors de la lecture suivante du profil. La migration de l'identité libre vers le JWT est isolée dans CRT-22. Demander les relectures de B et C avant fusion.

### CRT-21 préciser la revue des services, des erreurs et de la corrélation

Base main à d340c70. Branche CRT-21-conventions-services, commit 2801ecb. Relire CONVENTIONS.md sur les rôles des couches, le format des erreurs, la corrélation et le contrôle des nouveaux services. Diff contrôlé. Pas de modification d'un contrat ou d'une application dans cette branche. La revue est indépendante de CRT-19.

### CRT-22 signer les JWT du socle et contrôler les identités à la Gateway

Base CRT-19-correction-regles-roles à 35896f2. Branche CRT-22-authentification-jwt, commits e386ad0 et 661181f. Ajouter le vérificateur jwt-core, signer dans le User Service, remplacer les deux en-têtes à la Gateway et revalider le compte au niveau du User Service. La deuxième modification précise l'ordre de chargement des clés. Le jeton provisoire reste limité au changement de mot de passe.

23 tests User et 2 Gateway réussis, puis démarrage de la chaîne locale. Revue B/C indispensable avant migration des clients, restriction des routes du Switch et distribution des clés. Une activation non coordonnée interromprait les clients qui envoient seulement un identifiant. Voir les [conditions de sécurité](security.md).

CRT-18 est déjà intégré par la PR nº 8. Recueillir les confirmations des membres dans le ticket existant. Aucune nouvelle PR prévue pour cette fusion.

## Acquéreur

Le dépôt n'avait aucune branche distante à l'audit. Soumettre à l'administrateur la racine minimale 4d5fcf1, qui contient uniquement .gitignore. Après accord distinct de publication, faire établir la base principale protégée sur cette racine. Si l'administrateur choisit une autre racine, réexaminer la filiation avant de publier. Ne forcer aucune référence.

Le tableau suit l'historique local. Chaque base est la branche de comparaison pour isoler le diff. Les dépendances métier sont dans le suivi. Examiner les branches dans l'ordre et, lorsque la base est intégrée, vérifier le diff par rapport à main avant de cibler main. Conserver les commits communs lors des fusions validées. Ne pas envoyer un changement métier partiel vers l'environnement partagé. Les branches de complément CRT-52, CRT-43 et CRT-41 contiennent la recette finale associée à ces tickets.

| Branche | Base locale | Titre proposé | Vérification ou limite à faire figurer dans la description |
|---|---|---|---|
| CRT-31-racine-locale | aucune | CRT-31 initialiser la racine du dépôt avec les exclusions Git | Proposition de racine limitée au .gitignore. Approbation administrateur requise |
| CRT-31-initialisation-acquereur | CRT-31-racine-locale | CRT-31 créer le service Spring Boot et l’application Angular | JAR, application Angular et lancement sur ports éphémères |
| CRT-112-suivi-initial | CRT-31-initialisation-acquereur | CRT-112 tracer les critères Jira et les premières vérifications | Journal du 22 et du 23, registre des 31 clés |
| CRT-94-conventions-acquereur | CRT-112-suivi-initial | CRT-94 contrôler le JWT, la corrélation et les erreurs ProblemDetail | Santé, springdoc, corrélation et erreurs HTTP |
| CRT-42-transactions | CRT-94-conventions-acquereur | CRT-42 persister les paiements et contrôler montants, cartes et transitions | Création, UUID, centimes et transitions sur H2 et PostgreSQL |
| CRT-43-client-switch | CRT-42-transactions | CRT-43 appeler les cinq opérations du Switch avec Eureka et une limite de dix secondes | HTTP, contrat, GET et POST réels avec B à banque simulée |
| CRT-100-unicite-commandes | CRT-43-client-switch | CRT-100 réserver une transaction par commande et transmettre carte et OTP | Deux envois concurrents, un seul appel, conflit sur montant et rejeu via B |
| CRT-52-suivi-tardif | CRT-100-unicite-commandes | CRT-52 vérifier les décisions tardives sans rejouer l’autorisation | Délai HTTP, refus contradictoire, reversal doublé et défi tardif |
| CRT-64-historique | CRT-52-suivi-tardif | CRT-64 filtrer et isoler les historiques par commerçant | Filtres et accès d’un tiers refusé, liste dans Chrome |
| CRT-66-annulation | CRT-64-historique | CRT-66 annuler sur confirmation du Switch avant capture | Rejeu, refus après capture et dialogue dans Chrome |
| CRT-103-remboursements | CRT-66-annulation | CRT-103 réserver les remboursements et vérifier le cumul confirmé | Cumul, plafond, concurrence et réservation incertaine |
| CRT-67-releves | CRT-103-remboursements | CRT-67 agréger les mouvements par jour UTC et exporter en CSV | Net, mouvements UTC, semaine et CSV |
| CRT-63-terminal | CRT-67-releves | CRT-63 ouvrir des sessions TPE à usage unique | Session TPE carte, échéance 300 s, prix et rejeu |
| CRT-86-design-system | CRT-63-terminal | CRT-86 décliner les variables Figma et les composants PrimeNG | 30 paires de couleurs, compilation et images visibles |
| CRT-118-traductions | CRT-86-design-system | CRT-118 centraliser les libellés français, anglais et arabes | Clés de traduction, centimes et compilation des trois langues |
| CRT-89-preferences | CRT-118-traductions | CRT-89 activer les préférences de langue et de thème sans rechargement | Préférences, arabe et mode sombre |
| CRT-124-entete | CRT-89-preferences | CRT-124 relier l’en-tête et les requêtes de la boutique à la session du socle | En-tête et Accept-Language vérifiés dans Chrome |
| CRT-40-checkout | CRT-124-entete | CRT-40 valider la carte et soumettre une commande sans double clic | Luhn, formulaire, envoi unique, mobile |
| CRT-41-resultats | CRT-40-checkout | CRT-41 présenter le défi OTP et suivre la décision sans nouvelle autorisation | Attente, refus, défi et décision dans Chrome |
| CRT-65-dialogue-remboursement | CRT-41-resultats | CRT-65 confirmer les remboursements et afficher le montant restant | Contrôle du reste et demande partielle dans Chrome |
| CRT-115-espace-commercant | CRT-65-dialogue-remboursement | CRT-115 assembler le tableau de bord, les filtres, le terminal et les relevés | Tableau, historique, formulaires et vues comparées aux maquettes |
| CRT-121-rtl | CRT-115-espace-commercant | CRT-121 adapter la navigation mobile, les icônes et les pourcentages RTL | Arabe à 390 px, sens RTL et absence de débordement sur les vues testées |
| CRT-97-integration-continue | CRT-121-rtl | CRT-97 vérifier les contrats, PostgreSQL et les images avant publication sur main | Workflow analysé, commandes principales et images testées localement |
| CRT-25-environnement-commun | CRT-97-integration-continue | CRT-25 préparer Compose et les contrôles de l’environnement commun | Compose validé, procédure prête |
| CRT-27-deploiement | CRT-25-environnement-commun | CRT-27 conditionner la livraison approuvée et tester le retour arrière | Échec de santé et retour arrière simulés |
| CRT-38-regles-transverses | CRT-27-deploiement | CRT-38 formaliser les neuf règles et les arbitrages avec le Switch | Neuf règles et transitions rapprochées du contrat 0.2.0 |
| CRT-109-rapport-technique | CRT-38-regles-transverses | CRT-109 expliquer le parcours, les choix et les limites pour la soutenance | Rapport et diagrammes Mermaid présents |
| CRT-106-guide-de-lancement | CRT-109-rapport-technique | CRT-106 documenter le lancement, la sécurité et les trente scénarios de recette | Guide, commandes utilisées et liens locaux vérifiés |
| CRT-52-expiration-otp | CRT-106-guide-de-lancement | CRT-52 respecter l’échéance des défis OTP découverts par consultation | Délai HTTP, refus contradictoire, reversal doublé et défi tardif |
| CRT-43-tests-de-contrat | CRT-52-expiration-otp | CRT-43 vérifier les champs requis, les formats et les décisions du Switch | HTTP, contrat, GET et POST réels avec B à banque simulée |
| CRT-41-tests-ecrans | CRT-43-tests-de-contrat | CRT-41 vérifier les écrans de refus et d’expiration OTP dans Chrome | Attente, refus, défi et décision dans Chrome |
| CRT-112-journal-final | CRT-41-tests-ecrans | CRT-112 consigner les preuves, les branches et les validations en attente | Liens, correspondance des 31 clés avec Jira et contrôle des bases Git |

Pour chaque revue, décrire l'impact client, les migrations éventuelles, la preuve locale et l'action restante indiquée dans le suivi. Ne joindre aucune capture de carte ni de jeton. Confirmer l'absence de changement dans les dépôts B et C, la CI verte et l'approbation requise avant fusion. La publication et la création de PR sont soumises à une autorisation séparée.
