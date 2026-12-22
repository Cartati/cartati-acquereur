# CARTATI • Banque acquéreur et espace commerçant

Dépôt de l'équipe A. Java 21, Maven Wrapper 3.9.9, Angular et PrimeNG. Le navigateur contacte la Gateway sur le port 8080. Le service acquéreur écoute sur 8083 et découvre le Switch via Eureka.

Depuis acquereur, exécuter `./mvnw verify`. Depuis acquereur-app, exécuter `npm ci`, `npm test`, `npm run build` et `npm start` (port 4200).

Créer une branche CRT par ticket, ouvrir une PR et attendre la CI et une relecture avant toute fusion dans main.
