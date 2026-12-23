# Exploitation de la partie acquéreur

## Préparer le serveur • CRT-25

Le serveur commun, son adresse, la terminaison TLS et l'accès SSH ne sont pas fournis. Le référent DevOps fait approuver ces éléments avant toute connexion. Les services de B et C et le socle ont leur propre cycle de déploiement.

1. Préparer Docker Engine et Compose v2 ou supérieur sur Linux. Vérifier `docker version`, `docker compose version`, `curl` et `flock`. Réserver l'accès SSH aux référents, avec clé dédiée et empreinte de l'hôte vérifiée hors bande.
2. Faire créer par l'administrateur PostgreSQL une base vide `cartati_acquereur` et un rôle propriétaire dédié. Restreindre les droits à cette base. Sur le serveur commun, ne jamais lancer de création ou de suppression de volume avec ce dépôt.
3. Relier le projet au réseau Docker externe de la plateforme. Le résolveur interne doit connaître `gateway-service:8080`, l'annuaire et PostgreSQL. La Gateway doit joindre `acquereur-service:8083`. Le Switch doit publier le nom `switch-service` dans le même Eureka. Contrôler les interfaces et les ports derrière un pare-feu avant exposition.
4. Installer une copie relue de `compose.yaml` et de `deploy/release.sh` dans un répertoire réservé au compte de déploiement. Fournir un fichier `.env` de mode 600 à partir du modèle, avec les URI internes, jamais localhost pour les autres conteneurs. Vérifier l'accès en lecture aux images privées GHCR. Conserver les valeurs secrètes hors Git, hors arguments de processus et hors logs.
5. Configurer le reverse proxy HTTPS de la plateforme vers le port de boucle locale 4200. Le frontal Angular envoie uniquement des requêtes relatives à la Gateway via Nginx. Aucune exposition publique directe du service A, de PostgreSQL, du Switch, d'Eureka ou d'Actuator. L'acheminement A → B doit rester sur le réseau de confiance. Prévoir du TLS interne avant toute utilisation avec des données réelles. CARTATI utilise uniquement des cartes fictives.
6. Faire valider l'URL publique avec les responsables. Vérifier le certificat, la réponse `/health` et le refus 401 d'une lecture de `/api/acquereur/v1/produits` anonyme. Après authentification, vérifier le catalogue et la propagation de la corrélation. Archiver le statut HTTP et le SHA uniquement.

## Variables

| Variable | Usage |
|---|---|
| DB_URL, DB_USERNAME, DB_PASSWORD | JDBC et rôle du seul service acquéreur |
| JWT_PUBLIC_KEY | Clé publique RSA du socle, X.509 DER encodé Base64 |
| PAYMENT_FINGERPRINT_KEY | Clé aléatoire propre à A, stable entre versions et instances. Prévoir une migration avant rotation |
| MERCHANT_USER_ID | UUID du CLIENT commerçant ou AGENT habilité, vide pour fermer la gestion |
| MERCHANT_ID | Identifiant de la boutique, COM-0001 par défaut |
| EUREKA_URL | Adresse avec le suffixe /eureka/ |
| CARTATI_NETWORK | Réseau externe de la plateforme, cartati par défaut |
| IMAGE_TAG | SHA court choisi par la procédure, local pour un build Compose |
| CARTATI_DELAI | Durée côté A, 10s par défaut. Changer uniquement pour un test contrôlé |

## Diagnostic

- Lire `docker compose ps`, vérifier l'état de santé puis `docker compose exec -T acquereur-service wget -qO- http://127.0.0.1:8083/actuator/info` pour la version.
- En cas de 401, contrôler l'heure, l'émetteur et la clé publique. En cas de 403 sur le commerçant, vérifier l'association serveur et le changement du mot de passe provisoire. Ne jamais coller un JWT dans un ticket.
- Pour un 502 ou 503, vérifier le réseau, les noms Eureka et le statut du Switch. Filtrer les logs métier par UUID ou corrélation. Une décision incertaine se traite par consultation. Ne jamais rejouer une autorisation pour diagnostiquer un incident.
- En cas d'erreur Flyway, vérifier la base et les droits, le schéma et la sauvegarde. Ne pas effacer le volume, modifier une migration appliquée ou réinitialiser l'historique.
- Le redémarrage `unless-stopped` couvre les arrêts du processus. La seule dégradation du health check nécessite une alerte ou une intervention de l'orchestrateur.

## Livraison et reprise • CRT-27

Seule une exécution sur main après revue et CI verte publie les images. Le workflow désactive le déploiement tant que la variable de dépôt `CARTATI_DEPLOY_APPROVED` est absente ou différente de `true`. Son activation requiert un accord explicite. Configurer l'environnement protégé `integration-cartati` et ses relecteurs, puis les secrets `DEPLOY_KEY`, `DEPLOY_TARGET` (compte@hôte), `DEPLOY_KNOWN_HOSTS`. Installer le répertoire approuvé dans le dossier personnel de ce compte, sous `cartati-acquereur`. Restreindre la clé à l'exécution de la procédure de livraison.

Le script accepte un SHA de sept caractères hexadécimaux. Il prend un verrou exclusif, télécharge les deux images de même version et attend la santé des conteneurs. Il contrôle ensuite la version Actuator, le frontal et le refus des appels anonymes par la Gateway. Il enregistre le SHA dans `.release/current` seulement après succès. Une erreur provoque une tentative de restauration du dernier SHA sain et laisse le pipeline en échec. Sans version antérieure, intervenir manuellement.

Après autorisation, un retour manuel se fait avec `./deploy/release.sh "$SHA_PRECEDENT"` sur le serveur. Vérifier les mêmes sondes puis la consultation d'une transaction déjà connue. Le retour d'image ne restaure aucune base. Exiger des migrations compatibles avec la version précédente et une sauvegarde testée. Mettre à jour les fichiers Compose et le script par revue de configuration séparée en cas de changement.

Le test `bash deploy/test-release.sh` fournit des commandes factices dans un répertoire temporaire et vérifie succès, refus de version et restauration. Il ne contacte aucun serveur.
