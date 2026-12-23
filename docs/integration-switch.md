# Intégration et arbitrages à soumettre

Sources consultées le 22 décembre. Le [brief Jira](https://reda24tkd.atlassian.net/browse/CRT-43) et les maquettes indiquent des responsabilités. Le socle définit les noms et le contrat réseau. La clé de projet réelle est CRT malgré la mention CFL dans le cahier.

| Question | Constat vérifié | Choix local et décision attendue |
|---|---|---|
| Service commerçant et routes • CRT-31/64 | Figma 20:593 évoque merchant-service sans route définitive. Conventions et Gateway réservent 8083 à A | Module interne, API /api/acquereur/v1/commercant. Aucun nouveau port. Demander nom, port et routage avant extraction |
| Ports C • CRT-17 | Cartes 8083, autorisation 8084, réconciliation 8085 et nom cartes-service dans 03a61fe | Faire aligner C sur 8084 à 8086 et carte-service. Le socle d340c70 n'a pas encore les routes C |
| Contrats • CRT-34/35/36/37/39 | CRT-39 apparaît terminé mais aucun commentaire d'approbation retourné, pas de tag local v1.0.0. API B et commun disponibles en 0.2.0 | Demander la référence approuvée au coordinateur. CI compare les champs et types. Aucun changement de contrat partagé |
| Autorisation et capture • CRT-43/67 | Paiement capturé à l'inclusion en compensation. Pas de POST capture | Accepter CAPTUREE sur GET après AUTORISEE. Quel horodatage, quel événement ou quelle consultation garantira la remontée des captures sans navigateur ? |
| QR • CRT-63 | Le brief et Jira exigent la lecture d'un QR tokenisé émis par le mobile. La vue 13:173 illustre un QR affiché par la caisse. Le contrat exclut le portefeuille | TPE carte disponible. QR signalé indisponible. Faire valider avec B/C le sens de lecture, le format token + cryptogramme, la durée, l'anti-rejeu et la réponse avant transmission |
| OTP • CRT-40/50 | 6 chiffres, 5 min. Figma suggère le renvoi à 30 s. CRT-50 évoque 3 essais, le contrat répond REFUSEE ou ANNULEE à expiration | Le client n'émet ni ne vérifie le code. Quel statut pour les essais restants et quelle opération pour renvoyer ? Aucun succès de renvoi simulé |
| Authentification • CRT-22 | Login, Gateway et A utilisent un JWT signé. B et C n'ont pas été modifiés | Valider les claims et l'audience interservices. Définir le droit machine pour les traitements en arrière-plan, protéger les routes financières du Switch contre un accès externe et décider de la révocation anticipée |
| Identité et accès commerçant • CRT-22/64 | Figma cite CLIENT commerçant ou AGENT | Un UUID autorisé dans la configuration pour Atlas Informatique. Le navigateur ne choisit jamais le commerçant. Valider une source d'habilitations multi-commerçants |
| PAN • CRT-38/43 | Le contrat exige un PAN complet au départ malgré la règle de masquage | Confirmer l'exception transitoire avec A/B/C. Utiliser des données fictives et isoler le transport interne |
| Annulation • CRT-66 | Contrat plus large que le ticket | Action commerçant limitée à AUTORISEE. ANNULEE est rejouable. Les autres annulations viennent du Switch |
| Remboursements • CRT-65/103 | Jira exige une capture et permet plusieurs partiels. Le contrat indique REMBOURSEE dès le premier partiel | Autoriser un nouveau partiel uniquement sur capture avérée avec reste positif. B doit confirmer comment rapprocher une demande incertaine si le cumul seul ne suffit pas |
| Kafka et relevés • CRT-35/67 | Schéma B/C et topics non disponibles | A agrège l'historique local. Définir le rapprochement et la date de valeur avant de produire des relevés de compensation |
| Serveur et images • CRT-25/27/97 | Aucune adresse ou cible approuvée. Noms proposés acquereur-app et acquereur-service | Valider hébergement, réseau, accès GHCR et approbateurs. Voir [déploiement](deployment.md) |
| Design et langue • CRT-86/87/89/124 | [Figma](https://www.figma.com/design/f7uK3SoaNRcZEZAeaf7TP7/Cartati-design?node-id=5-4) et CRT-87 définissent Accept-Language. CRT-124 concerne l'en-tête visuel | Thème local uniquement. A propose de partager src/tokens.css, shared/ et les clés i18n en bibliothèque versionnée après revue |

## Compatibilité vérifiée sur B à 098f2b7

| Opération sous /api/switch/v1 | Exposition chez B | Vérification |
|---|---|---|
| POST /autorisations | Oui | Appel local via Eureka, réponse métier simulée par BanqueEmettriceSimulee |
| GET /transactions/{transactionId} | Oui | Consultation après délai et contrôle de cohérence |
| POST /autorisations/{transactionId}/otp | Absente | Doublure dans les tests de service |
| POST /transactions/{transactionId}/annulation | Absente | Doublure dans les tests de service |
| POST /transactions/{transactionId}/remboursements | Absente | Doublure dans les tests de service |

La version B observée requiert une surcharge locale du nom de service et du port. Le script d'intégration utilise une archive temporaire et des ports de boucle locale. Aucun changement du dépôt B. La banque simulée décide sur le BIN de test et un plafond, sans compte bancaire, provision ou authentification OTP réels.
