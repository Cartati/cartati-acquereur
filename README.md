# CARTATI • Équipe A

La boutique Atlas Informatique, le terminal de caisse et le portail commerçant partagent une application Angular. Le service Spring Boot acquéreur persiste les demandes sur PostgreSQL et communique avec le Switch découvert dans Eureka. **Utiliser uniquement des données fictives.** La banque du Switch local est simulée. Le QR du portefeuille, la capture effective et l'intégration bancaire de l'OTP, des annulations et remboursements nécessitent encore B et C.

- [État, branches et reprise](docs/implementation-progress.md) · [31 tickets Jira](docs/ticket-traceability.md)
- [Rapport et diagrammes](docs/rapport.md) · [Règles métier](docs/business-rules.md) · [Interfaces interéquipes](docs/integration-switch.md)
- [Tests et démonstration](docs/testing.md) · [Déploiement](docs/deployment.md) · [Journal IA](docs/ai-journal.md)
- [OpenAPI de l'acquéreur](contracts/acquereur.json) · [Sécurité](docs/security.md) · [Préparation des PR](docs/pull-requests.md)

## Prérequis

Linux, JDK 21, wrapper Maven 3.9.9 fourni, PostgreSQL 16, Docker et Compose, Node 24 et npm. Pour les scénarios locaux, prévoir Python 3, OpenSSL, tar, Google Chrome et les clones voisins cartati-socle et cartati-switch. Le socle doit intégrer le code de la branche locale `CRT-22-authentification-jwt`. Le main inspecté au début du chantier ne délivre pas de JWT. Vérifier les branches locales sans écraser de modifications.

| Composant | Port | Rôle |
|---|---|---|
| discovery-service | 8761 | Annuaire |
| user-service | 8081 | Login et signature |
| gateway-service | 8080 | Entrée API |
| switch-service | 8082 | Routage B |
| acquereur-service | 8083 | Commandes et paiements A |
| acquereur-app | 4200 | Navigateur et proxy vers la Gateway |

Attention au conflit avec le service cartes de C à 03a61fe. Il utilise encore 8083. Voir la [liste des écarts](docs/integration-switch.md) avant tout démarrage commun.

## Vérification rapide depuis ce dépôt

Ces commandes n'utilisent ni la base PostgreSQL partagée ni des identifiants réels. Les tests Maven actifs par défaut utilisent H2 et désactivent Eureka. L'option de contrat est requise pour comparer aux schémas du clone voisin.

```bash
(cd ../cartati-socle && ./mvnw -B -ntp verify)
(cd acquereur && ./mvnw -B -ntp verify -Dcartati.contracts=../../cartati-socle/contracts)
python3 contracts/check.py
(cd acquereur-app && npm ci && npm test && npm run build && npx playwright test)
bash deploy/test-release.sh
python3 scripts/integration.py
```

La dernière commande utilise une archive temporaire de la branche courante de B et cinq JVM sur ports locaux aléatoires. Les tests Playwright interceptent l'API dans le navigateur. Le script Python joint réellement la Gateway, les services du socle et B. Voir [les différences entre scénarios](docs/testing.md).

## Préparer la configuration locale

1. Dans le socle, préparer les variables PostgreSQL et le premier administrateur selon son README. Dans une session sans traçage, générer une paire RSA comme décrit dans la section CRT-22 du socle. La valeur publique doit être identique dans le User Service, la Gateway et A. La clé privée reste exclusivement au User Service.
2. Faire créer le rôle et la base dédiés sur le serveur PostgreSQL de développement si nécessaire. Exemple pour un administrateur local, dans psql, sur une instance où ces deux noms sont libres.

```sql
CREATE ROLE cartati_acquereur LOGIN;
\password cartati_acquereur
CREATE DATABASE cartati_acquereur OWNER cartati_acquereur;
```

3. Depuis le dépôt A, créer un fichier local protégé sans écraser une configuration existante.

```bash
umask 077
test -e .env || cp .env.example .env
git check-ignore .env
```

4. Renseigner DB_URL, DB_USERNAME et DB_PASSWORD pour cette base uniquement. Configurer JWT_PUBLIC_KEY avec la clé publique en Base64 DER X.509 du socle, et PAYMENT_FINGERPRINT_KEY avec une valeur aléatoire d'au moins 32 octets, différente des clés JWT et stable entre instances. Pour générer ce dernier champ une fois dans le modèle vide sans l'afficher, exécuter la commande suivante.

```bash
python3 - <<'PY'
from pathlib import Path
import secrets
p = Path(".env")
s = p.read_text()
p.write_text(s.replace("PAYMENT_FINGERPRINT_KEY=\n", "PAYMENT_FINGERPRINT_KEY=" + secrets.token_hex(32) + "\n"))
PY
```

5. MERCHANT_USER_ID est l'UUID d'un CLIENT commerçant ou AGENT enregistré dans le socle. Laisser vide pour interdire le portail. L'administrateur peut créer un compte via le POST /api/users de la Gateway avec son jeton normal. Le champ user.id de la réponse est l'UUID à reporter. Transmettre le mot de passe temporaire par un canal privé, ne pas journaliser cette réponse. Le premier login impose son changement. Un ADMIN n'obtient pas automatiquement le rôle commerçant.

## Lancer les services

Construire les JAR avec les commandes de vérification. Utiliser des terminaux distincts, en respectant cet ordre. Pour le User Service uniquement, charger les variables du socle dans sa session. Pour la Gateway, fournir uniquement la clé publique et ses variables réseau. Le démarrage par JAR inclut déjà le module jwt-core.

```bash
java -jar ../cartati-socle/discovery-service/target/discovery-service-*.jar
java -jar ../cartati-socle/user-service/target/user-service-*.jar
java -jar ../cartati-socle/gateway-service/target/gateway-service-*.jar
```

Faire démarrer le Switch selon le README de B avec sa propre base et ses variables. À la révision 098f2b7, il faut notamment transmettre `SPRING_APPLICATION_NAME=switch-service`, `SERVER_PORT=8082` et `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://localhost:8761/eureka/`. Confirmer l'enregistrement dans l'annuaire. Pour A, charger uniquement un fichier .env local de confiance au format Bash. Citer les valeurs contenant des caractères spéciaux.

```bash
set +x
set -a
source .env
set +a
java -jar acquereur/target/acquereur-service-*.jar
```

Dans un terminal sans secrets, démarrer Angular.

```bash
cd acquereur-app
npm start
```

Ouvrir [la boutique](http://localhost:4200/boutique) ou [le portail](http://localhost:4200/commercant/dashboard). Le proxy Angular transfère les requêtes relatives à la Gateway. Une actualisation complète exige une nouvelle connexion, puis le chemin de la commande est restauré. Tester avec le profil autorisé et les seules données de démonstration. Le rechargement ne crée pas une nouvelle commande.

- Santé locale via [Actuator](http://localhost:8083/actuator/health), API locale via [Swagger UI](http://localhost:8083/swagger-ui.html). Le navigateur métier ne contacte jamais directement 8083.
- En cas de 503, contrôler les enregistrements Eureka avant d'initier un nouveau paiement. Une transaction incertaine se consulte par son identifiant. Voir [diagnostic et rollback](docs/deployment.md).
- Arrêter les processus locaux avec Ctrl+C. Ne supprimer aucun volume.

## Images et déploiement

Construire les JAR et Angular avant Docker. Les Dockerfiles ne copient que les artefacts vérifiés et la configuration Nginx. Les étapes de compilation et d'exécution sont ainsi séparées sans deuxième compilation dans l'image.

```bash
docker build -t cartati-acquereur-service:verification acquereur
docker build -t cartati-acquereur-app:verification acquereur-app
docker compose config --quiet
```

Le Compose cible un réseau commun existant. Adapter les adresses des dépendances avant utilisation. Aucun serveur n'est configuré par défaut. La [procédure](docs/deployment.md) détaille les droits, les secrets, le contrôle de version et la reprise.

## Contribution

Une branche par ticket, un titre et un commit en français commençant par CRT-<numéro>. Relecture et CI verte avant fusion par merge commit. Ne pas pousser directement sur main. La racine proposée 4d5fcf1 requiert l'accord de l'administrateur avant toute publication. Les modifications de contrat partagé requièrent l'accord des équipes concernées.
